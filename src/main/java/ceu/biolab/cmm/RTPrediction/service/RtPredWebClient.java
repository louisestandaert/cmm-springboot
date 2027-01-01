package ceu.biolab.cmm.RTPrediction.service;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.CookieStore;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class RtPredWebClient {

    private static final String PREDICT_URL = "https://rtpred.ca/predict/";
    private static final String SHOW_PREDICT_URL = "https://rtpred.ca/show_predict/";
    private static final String FALLBACK_CHROMATOGRAPHIC_CONDITION = "AjsUoB_converted";

    private static final Pattern CSRF_PATTERN = Pattern.compile(
            "name=[\"']csrfmiddlewaretoken[\"'][^>]*value=[\"']([^\"']+)[\"']",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern INPUT_TAG_PATTERN =
            Pattern.compile("(?is)<input\\b[^>]*>");
    private static final Pattern NAME_ATTR_PATTERN =
            Pattern.compile("(?is)\\bname\\s*=\\s*[\"']([^\"']+)[\"']");
    private static final Pattern VALUE_ATTR_PATTERN =
            Pattern.compile("(?is)\\bvalue\\s*=\\s*[\"']([^\"']*)[\"']");

    private static final Map<String, String> CONDITION_ALIASES = Map.ofEntries(
            Map.entry("ajsuob_con", "AjsUoB_converted"),
            Map.entry("ajsuob", "AjsUoB_converted"),
            Map.entry("ajsuob_converted", "AjsUoB_converted"),
            Map.entry("ajsuob = accucore 150 amide hilic with 10mm ammonium formate, 0.1% formic acid", "AjsUoB_converted")
    );

    private final HttpClient httpClient;
    private final CookieManager cookieManager;

    /**
     * Initializes the HTTP client with a shared CookieManager so session cookies
     * returned by GET /predict/ are automatically sent with POST /show_predict/.
     */
    public RtPredWebClient() {
        CookieManager manager = new CookieManager();
        manager.setCookiePolicy(CookiePolicy.ACCEPT_ALL);
        this.httpClient = HttpClient.newBuilder()
                .cookieHandler(manager)
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.cookieManager = manager;
    }

    /**
     * Sends a list of SMILES strings and the requested chromatographic condition (CC)
     * to RT-Pred, scrapes the returned HTML, and returns the predicted retention times
     * in the same order as the input list.
     */
    public List<Double> predictRetentionTimes(List<String> smilesList, String chromatographicCondition)
            throws IOException, InterruptedException {
        if (smilesList == null || smilesList.isEmpty()) {
            return Collections.emptyList();
        }

        // 1. Fetch /predict/ to establish session cookies and retrieve tokens
        HttpRequest getRequest = HttpRequest.newBuilder()
                .uri(URI.create(PREDICT_URL))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();

        HttpResponse<String> getResponse = httpClient.send(getRequest, HttpResponse.BodyHandlers.ofString());
        if (getResponse.statusCode() >= 400) {
            throw new IOException("Failed to initialize RT-Pred session. HTTP " + getResponse.statusCode());
        }

        String getBody = getResponse.body();
        String csrfToken = extractCsrfToken(getBody);
        String authenticityToken = extractInputValue(getBody, "authenticity_token");

        CookieStore cookieStore = cookieManager.getCookieStore();
        System.out.println("RT-Pred cookies after GET: " + cookieStore.getCookies());
        System.out.println("RT-Pred CSRF extracted (blank=" + csrfToken.isBlank() + "): " + csrfToken);

        if (csrfToken.isBlank()) {
            String getSnippet = getBody == null ? "" : getBody.substring(0, Math.min(getBody.length(), 500));
            throw new IOException("Missing csrfmiddlewaretoken from GET /predict/. Snippet: " + getSnippet);
        }
        if (authenticityToken.isBlank()) {
            throw new IOException("Missing authenticity_token from GET /predict/");
        }

        // 2. Normalize CC aliases (e.g. AjsUoB_con -> AjsUoB_converted), falling back if blank
        String modelToUse = resolveChromatographicCondition(normalizeCondition(chromatographicCondition));

        // 3. Build CSV payload without header and with one SMILES per row in input order
        String csvContent = buildCsvWithoutHeader(smilesList);

        // 4. Build and send the multipart/form-data POST request to /show_predict/
        String boundary = "----CmmBoundary" + UUID.randomUUID().toString().replace("-", "");
        byte[] bodyBytes = buildMultipartBody(boundary, csrfToken, authenticityToken, modelToUse, csvContent);

        HttpRequest postRequest = HttpRequest.newBuilder()
                .uri(URI.create(SHOW_PREDICT_URL))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .header("Referer", PREDICT_URL)
                .POST(HttpRequest.BodyPublishers.ofByteArray(bodyBytes))
                .build();

        HttpResponse<String> postResponse = httpClient.send(postRequest, HttpResponse.BodyHandlers.ofString());
        if (postResponse.statusCode() >= 400) {
            String postBody = postResponse.body();
            String postSnippet = postBody == null ? "" : postBody.substring(0, Math.min(postBody.length(), 1000));
            System.err.println("RT-Pred POST " + postResponse.statusCode() + " headers: " + postResponse.headers().map());
            System.err.println("RT-Pred POST " + postResponse.statusCode() + " body snippet:\n" + postSnippet);
            throw new IOException("Failed to retrieve predictions from RT-Pred. HTTP " + postResponse.statusCode());
        }

        // 5. Scrape and parse retention time values from the returned HTML
        return parseRetentionTimesFromHtml(postResponse.body());
    }

    /**
     * Returns the trimmed chromatographic condition from the input JSON if present,
     * or falls back to the default model identifier when null or blank.
     */
    private String resolveChromatographicCondition(String chromatographicCondition) {
        if (chromatographicCondition != null && !chromatographicCondition.isBlank()) {
            return chromatographicCondition.trim();
        }
        return FALLBACK_CHROMATOGRAPHIC_CONDITION;
    }

    /**
     * Extracts the CSRF token value from the hidden input field in the /predict/ HTML.
     */
    private String extractCsrfToken(String html) {
        if (html == null) {
            return "";
        }
        Matcher matcher = CSRF_PATTERN.matcher(html);
        return matcher.find() ? matcher.group(1) : "";
    }

    /**
     * Extracts the value attribute of an <input> element matching the given name attribute.
     */
    private String extractInputValue(String html, String targetName) {
        if (html == null || html.isBlank()) {
            return "";
        }
        Matcher tagMatcher = INPUT_TAG_PATTERN.matcher(html);
        while (tagMatcher.find()) {
            String tag = tagMatcher.group();
            Matcher nameMatcher = NAME_ATTR_PATTERN.matcher(tag);
            if (nameMatcher.find() && targetName.equals(nameMatcher.group(1))) {
                Matcher valueMatcher = VALUE_ATTR_PATTERN.matcher(tag);
                if (valueMatcher.find()) {
                    return valueMatcher.group(1).trim();
                }
            }
        }
        return "";
    }

    /**
     * Normalizes known chromatographic condition labels/aliases to RT-Pred's option values.
     */
    private String normalizeCondition(String rawCondition) {
        if (rawCondition == null || rawCondition.isBlank()) {
            return FALLBACK_CHROMATOGRAPHIC_CONDITION;
        }
        String trimmed = rawCondition.trim();
        String mapped = CONDITION_ALIASES.get(trimmed.toLowerCase(Locale.ROOT));
        return mapped != null ? mapped : trimmed;
    }

    /**
     * Formats SMILES strings into a CSV body with no header row and one SMILES per line.
     */
    private String buildCsvWithoutHeader(List<String> smilesList) {
        if (smilesList == null || smilesList.isEmpty()) {
            return "";
        }
        List<String> rows = new ArrayList<>(smilesList.size());
        for (String smiles : smilesList) {
            rows.add(smiles != null ? smiles.trim() : "");
        }
        return String.join("\n", rows) + "\n";
    }

    /**
     * Builds the multipart/form-data request payload containing the CSRF token,
     * utf8 flag, authenticity token, selected_CM chromatographic condition, and csv_input file part.
     */
    private byte[] buildMultipartBody(
            String boundary,
            String csrfToken,
            String authenticityToken,
            String chromatographicCondition,
            String csvContent
    ) {
        StringBuilder sb = new StringBuilder();

        if (csrfToken != null && !csrfToken.isBlank()) {
            appendTextField(sb, boundary, "csrfmiddlewaretoken", csrfToken);
        }
        appendTextField(sb, boundary, "utf8", "✓");
        if (authenticityToken != null && !authenticityToken.isBlank()) {
            appendTextField(sb, boundary, "authenticity_token", authenticityToken);
        }
        if (chromatographicCondition != null && !chromatographicCondition.isBlank()) {
            appendTextField(sb, boundary, "selected_CM", chromatographicCondition);
        }

        sb.append("--").append(boundary).append("\r\n");
        sb.append("Content-Disposition: form-data; name=\"csv_input\"; filename=\"input.csv\"\r\n");
        sb.append("Content-Type: text/csv\r\n\r\n");
        sb.append(csvContent).append("\r\n");

        sb.append("--").append(boundary).append("--\r\n");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    /**
     * Appends a single text form field to a multipart/form-data payload builder.
     */
    private void appendTextField(StringBuilder sb, String boundary, String name, String value) {
        sb.append("--").append(boundary).append("\r\n");
        sb.append("Content-Disposition: form-data; name=\"").append(name).append("\"\r\n\r\n");
        sb.append(value).append("\r\n");
    }

    /**
     * Strips HTML tags from the /show_predict/ response and extracts the numeric
     * retention time values at the end of each result row.
     */
    private List<Double> parseRetentionTimesFromHtml(String html) {
        if (html == null || html.isBlank()) {
            return Collections.emptyList();
        }

        String plainText = html
                .replaceAll("(?i)</tr>|</div>|</p>|<br\\s*/?>", "\n")
                .replaceAll("<[^>]+>", " ");

        List<Double> retentionTimes = new ArrayList<>();
        for (String rawLine : plainText.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] tokens = line.split("\\s+");
            if (tokens.length >= 2) {
                Double value = tryParseDouble(tokens[tokens.length - 1]);
                if (value != null) {
                    retentionTimes.add(value);
                }
            }
        }
        return retentionTimes;
    }

    /**
     * Safely parses a token into a Double, returning null if it is not a valid number.
     */
    private Double tryParseDouble(String token) {
        if (token == null) {
            return null;
        }
        try {
            return Double.parseDouble(token.trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
package ceu.biolab.cmm.RTPrediction.service;

import ceu.biolab.cmm.RTPrediction.dto.ServerResponseDTO;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class ExternalService {

    private final RestClient restClient;

    // Spring Boot automatically injects the RestClient.Builder
    public ExternalService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder
                .baseUrl("http://localhost:8000") // Point this to your Python server running on port 8000
                .build();
    }

    public double getPredictionFromPython(String smile) {
        // Create a payload object matching what your Python server expects
        PythonRequestPayload payload = new PythonRequestPayload(smile);

        // Make the HTTP POST call to Python
        ServerResponseDTO response = restClient.post()
                .uri("/Rt_Prediction/")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(ServerResponseDTO.class);

        // Return the retention time, or 0.0 as a safety fallback if response is null
        return response != null ? response.getRetention_time() : 0.0;
    }

    // A tiny helper record for the JSON payload going to Python
    private record PythonRequestPayload(String SMILE) {
    }
}


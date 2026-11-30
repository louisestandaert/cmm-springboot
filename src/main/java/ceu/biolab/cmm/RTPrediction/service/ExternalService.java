package ceu.biolab.cmm.RTPrediction.service;

import ceu.biolab.cmm.RTPrediction.dto.ServerResponseDTO;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.List;

@Service
public class ExternalService {

    private final RestClient restClient;

    // Spring Boot automatically injects the RestClient.Builder
    public ExternalService(RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder
                .baseUrl("http://localhost:8000") // Point this to your Python server running on port 8000
                .build();
    }

    public List<Double> getPredictionFromPython(List<String> smiles) {
        // Create a payload object matching what your Python server expects
        PythonRequestPayload payload = new PythonRequestPayload(smiles);

        // Make the HTTP POST call to Python
        ServerResponseDTO response = restClient.post()
                .uri("/Rt_Prediction/")
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(ServerResponseDTO.class);

        if (response != null && response.getRetention_time() != null) {
            return response.getRetention_time();
        }
        return Collections.emptyList();
    }

    // A tiny helper record for the JSON payload going to Python
    private record PythonRequestPayload(List<String> SMILE) {
    }
}


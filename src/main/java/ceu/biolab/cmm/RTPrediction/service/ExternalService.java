package ceu.biolab.cmm.RTPrediction.service;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ExternalService {

    private final RtPredWebClient rtPredWebClient;

    public ExternalService(RtPredWebClient rtPredWebClient) {
        this.rtPredWebClient = rtPredWebClient;
    }

    public List<Double> getPredictionFromRtPred(List<String> smilesList, String chromatographicCondition) {
        if (smilesList == null || smilesList.isEmpty()) {
            return Collections.emptyList();
        }

        try {
            return rtPredWebClient.predictRetentionTimes(smilesList, chromatographicCondition);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling RT-Pred", e);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to fetch retention times from RT-Pred", e);
        }
    }
}


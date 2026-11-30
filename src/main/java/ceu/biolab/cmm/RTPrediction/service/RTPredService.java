package ceu.biolab.cmm.RTPrediction.service;

import ceu.biolab.cmm.RTPrediction.domain.CompoundRTPredLouise;
import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredRequestDTO;
import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredResponseDTO;
import ceu.biolab.cmm.shared.domain.compound.Compound;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;



@Service
public class RTPredService {

    private final ExternalService externalService;

    public RTPredService(ExternalService externalService) {
        this.externalService = externalService;
    }

    public static List<Double> predictRTForCompounds(List<Compound> compounds) {
        if (compounds == null || compounds.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> smilesList = new ArrayList<>(compounds.size());
        for (Compound compound : compounds) {
            smilesList.add(compound != null ? compound.getSmiles() : null);
        }

        try {
            ExternalService externalService = SpringContext.getBean(ExternalService.class);
            List<Double> results = externalService.getPredictionFromPython(smilesList);

            if (results == null || results.size() != compounds.size()) {
                throw new IllegalStateException(
                        "Returned RT count (" + (results == null ? 0 : results.size()) +
                                ") does not match compounds count (" + compounds.size() + ")");
            }
            return results;

        } catch (Exception e) {
            System.out.println("CRITICAL ERROR IN PREDICTION:");
            e.printStackTrace();
            return Collections.nCopies(compounds.size(), 0.0);
        }
    }

    public CompoundRTPredResponseDTO calculateCompoundRTPred(CompoundRTPredRequestDTO request) {
        try {
            if (request == null || request.getCompounds() == null) {
                return new CompoundRTPredResponseDTO(Collections.emptyList());
            }

            List<Compound> compounds = request.getCompounds();
            List<Double> predictedRts = predictRTForCompounds(compounds);
            List<CompoundRTPredLouise> response = new ArrayList<>(compounds.size());

            for (int i = 0; i < compounds.size(); i++) {
                Compound compound = compounds.get(i);
                double rt = (predictedRts != null && i < predictedRts.size() && predictedRts.get(i) != null)
                        ? predictedRts.get(i)
                        : 0.0;

                CompoundRTPredLouise compoundTransformation = new CompoundRTPredLouise(compound);
                compoundTransformation.setRTPredLouise(rt);
                response.add(compoundTransformation);
            }

            return new CompoundRTPredResponseDTO(response);

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("ERROR:" + e.getMessage());
        }
        return null;
    }

}

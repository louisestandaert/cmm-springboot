package ceu.biolab.cmm.RTPrediction.service;

import ceu.biolab.cmm.RTPrediction.domain.CompoundRTPredLouise;
import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredRequestDTO;
import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredResponseDTO;
import ceu.biolab.cmm.shared.domain.compound.Compound;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


@Service
public class RTPredService {

    private final ExternalService externalService;

    public RTPredService(ExternalService externalService) {
        this.externalService = externalService;
    }

    public static double predictRTForCompound(Compound compound) {
        String smiles = compound.getSmiles();
        try {
            ExternalService externalService = SpringContext.getBean(ExternalService.class);

            double result = externalService.getPredictionFromPython(smiles);
            return result;

        } catch (Exception e) {
            System.out.println("CRITICAL ERROR IN PREDICTION:");
            e.printStackTrace();
            return 0.0;
        }
    }

    public CompoundRTPredResponseDTO calculateCompoundRTPred(CompoundRTPredRequestDTO request) {
        try {
            List<Compound> compounds = request.getCompounds();
            List<CompoundRTPredLouise> response = new ArrayList<>();

            for (Compound compound : compounds) {
                CompoundRTPredLouise compoundTransformation = new CompoundRTPredLouise(compound);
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

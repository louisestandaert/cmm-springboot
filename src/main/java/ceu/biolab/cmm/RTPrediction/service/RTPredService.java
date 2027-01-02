package ceu.biolab.cmm.RTPrediction.service;

import ceu.biolab.cmm.RTPrediction.domain.CompoundRTPredLouise;
import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredRequestDTO;
import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredResponseDTO;
import ceu.biolab.cmm.msSearch.dto.CompoundBatchSearchRequestDTO;
import ceu.biolab.cmm.msSearch.dto.CompoundSimpleSearchRequestDTO;
import ceu.biolab.cmm.msSearch.dto.RTSearchResponseDTO;
import ceu.biolab.cmm.msSearch.service.CompoundService;
import ceu.biolab.cmm.shared.domain.compound.Compound;
import ceu.biolab.cmm.shared.domain.msFeature.AnnotatedFeature;
import ceu.biolab.cmm.shared.domain.msFeature.Annotation;
import ceu.biolab.cmm.shared.domain.msFeature.AnnotationsByAdduct;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

@Service
public class RTPredService {

    private final ExternalService externalService;
    private final CompoundService compoundService;

    public RTPredService(ExternalService externalService, CompoundService compoundService) {
        this.externalService = externalService;
        this.compoundService = compoundService;
    }

    public List<Double> predictRTForCompounds(List<Compound> compounds, String chromatographicCondition) {
        if (compounds == null || compounds.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> smilesList = new ArrayList<>(compounds.size());
        for (Compound compound : compounds) {
            smilesList.add(compound != null ? compound.getSmiles() : null);
        }

        List<Double> results = externalService.getPredictionFromRtPred(smilesList, chromatographicCondition);
        if (results == null || results.size() != compounds.size()) {
            throw new IllegalStateException(
                    "Returned RT count (" + (results == null ? 0 : results.size()) +
                            ") does not match compounds count (" + compounds.size() + ")"
            );
        }
        return results;
    }

    public CompoundRTPredResponseDTO calculateCompoundRTPred(CompoundRTPredRequestDTO request) {
        if (request == null || request.getBatchSearch() == null) {
            return new CompoundRTPredResponseDTO(Collections.emptyList());
        }

        List<Compound> compounds = convertMzToCompounds(request);
        if (compounds.isEmpty()) {
            return new CompoundRTPredResponseDTO(Collections.emptyList());
        }

        List<Double> predictedRts = predictRTForCompounds(compounds, request.getChromatographicCondition());
        List<CompoundRTPredLouise> response = new ArrayList<>(compounds.size());

        for (int i = 0; i < compounds.size(); i++) {
            Compound compound = compounds.get(i);
            Double rt = predictedRts.get(i);
            if (rt == null) {
                throw new IllegalStateException("Missing RT prediction for compound at index " + i);
            }

            CompoundRTPredLouise compoundTransformation = new CompoundRTPredLouise(compound);
            compoundTransformation.setRTPredLouise(rt);
            response.add(compoundTransformation);
        }

        return new CompoundRTPredResponseDTO(response);
    }

    private List<Compound> convertMzToCompounds(CompoundRTPredRequestDTO request) {
        CompoundBatchSearchRequestDTO batch = request != null ? request.getBatchSearch() : null;
        if (batch == null || batch.getMzValues() == null || batch.getMzValues().isEmpty()) {
            return List.of();
        }
        if (batch.getMzValues().stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("mzValues must not contain null entries.");
        }

        List<Compound> compounds = new ArrayList<>();

        for (Double mz : batch.getMzValues()) {
            CompoundSimpleSearchRequestDTO simpleRequest = new CompoundSimpleSearchRequestDTO(
                    mz,
                    batch.getMzToleranceMode(),
                    batch.getTolerance(),
                    batch.getIonizationMode(),
                    batch.getAdductsString(),
                    batch.getDetectedAdduct(),
                    batch.getFormulaType(),
                    batch.getDatabases(),
                    batch.getMetaboliteType()
            );

            RTSearchResponseDTO result = compoundService.findCompoundsByMz(simpleRequest);
            if (result == null || result.getMSFeatures() == null) {
                continue;
            }

            for (AnnotatedFeature feature : result.getMSFeatures()) {
                if (feature == null || feature.getAnnotationsByAdducts() == null) {
                    continue;
                }
                for (AnnotationsByAdduct annotationByAdduct : feature.getAnnotationsByAdducts()) {
                    if (annotationByAdduct == null || annotationByAdduct.getAnnotations() == null) {
                        continue;
                    }
                    for (Annotation annotation : annotationByAdduct.getAnnotations()) {
                        if (annotation == null) {
                            continue;
                        }
                        Compound compound = annotation.getCompound();
                        if (compound != null) {
                            compounds.add(compound);
                        }
                    }
                }
            }
        }

        return compounds;
    }

    @Async("rtPredExecutor")
    public CompletableFuture<CompoundRTPredResponseDTO> calculateCompoundRTPredAsync(CompoundRTPredRequestDTO request) {
        CompoundRTPredResponseDTO response = calculateCompoundRTPred(request);
        return CompletableFuture.completedFuture(response);
    }
}
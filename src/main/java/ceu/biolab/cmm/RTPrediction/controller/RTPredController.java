package ceu.biolab.cmm.RTPrediction.controller;

import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredRequestDTO;
import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredResponseDTO;
import ceu.biolab.cmm.RTPrediction.service.RTPredService;
import ceu.biolab.cmm.msSearch.dto.CompoundBatchSearchRequestDTO;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api")
public class RTPredController {

    @Autowired
    private RTPredService rtPredService;


    @PostMapping("/RTPred")
    public CompletableFuture<ResponseEntity<CompoundRTPredResponseDTO>> predictFromMz(
            @Valid @RequestBody CompoundRTPredRequestDTO request
    ) {
        CompoundBatchSearchRequestDTO batch = request.getBatchSearch();
        if (batch == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "batchSearch must not be null.");
        }
        if (batch.getMzValues() != null && batch.getMzValues().stream().anyMatch(Objects::isNull)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "mzValues must not contain null entries.");
        }

        return rtPredService.calculateCompoundRTPredAsync(request)
                .thenApply(ResponseEntity::ok);
    }
}


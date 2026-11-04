package ceu.biolab.cmm.RTPrediction.controller;

import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredRequestDTO;
import ceu.biolab.cmm.RTPrediction.dto.CompoundRTPredResponseDTO;
import ceu.biolab.cmm.RTPrediction.service.RTPredService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class RTPredController {

    @Autowired
    private RTPredService rtPredService;

    @PostMapping({"/RTPred"})
    public CompoundRTPredResponseDTO calculateCompoundRTPred(@Valid @RequestBody CompoundRTPredRequestDTO request) {
        CompoundRTPredResponseDTO response = rtPredService.calculateCompoundRTPred(request);
        return response;
    }

}


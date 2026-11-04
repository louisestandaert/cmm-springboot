package ceu.biolab.cmm.RTPrediction.dto;

import ceu.biolab.cmm.RTPrediction.domain.CompoundRTPredLouise;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class CompoundRTPredResponseDTO {
    private List<CompoundRTPredLouise> compoundList;

    public CompoundRTPredResponseDTO(List<CompoundRTPredLouise> compounds) {
        this.compoundList = compounds;
    }


}

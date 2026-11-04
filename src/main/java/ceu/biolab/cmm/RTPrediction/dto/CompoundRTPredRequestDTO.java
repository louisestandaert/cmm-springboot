package ceu.biolab.cmm.RTPrediction.dto;


import ceu.biolab.cmm.shared.domain.compound.Compound;
import lombok.Data;

import java.util.List;

@Data
public class CompoundRTPredRequestDTO {
    private List<Compound> compounds;

}

package ceu.biolab.cmm.RTPrediction.domain;

import ceu.biolab.cmm.RTPrediction.service.RTPredService;
import ceu.biolab.cmm.shared.domain.compound.Compound;
import lombok.Data;
import lombok.experimental.SuperBuilder;


@Data
@SuperBuilder
public class CompoundRTPredLouise extends Compound {

    private final double rtPredLouise;

    public CompoundRTPredLouise(Compound compound) {
        super(compound);
        compound.setSmiles(this.getSmiles());
        compound.setCompoundName(this.getCompoundName());
        this.rtPredLouise = RTPredService.predictRTForCompound(compound);
    }

    private String extractSmiles(Compound compound) {
        try {
            return compound.getSmiles();
        } catch (Exception e) {
            // Fallback if parent getter fails
            return null;
        }
    }


}

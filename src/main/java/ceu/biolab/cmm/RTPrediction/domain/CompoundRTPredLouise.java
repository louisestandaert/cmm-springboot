package ceu.biolab.cmm.RTPrediction.domain;

import ceu.biolab.cmm.RTPrediction.service.RTPredService;
import ceu.biolab.cmm.shared.domain.compound.Compound;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Data
public class CompoundRTPredLouise extends Compound {

    private double rtPredLouise;

    public CompoundRTPredLouise(Compound compound, double rtPredLouise) {
        super(compound);
        this.rtPredLouise = rtPredLouise;
    }

    public CompoundRTPredLouise(Compound compound) {
        this(compound, 0.0);
    }

    public void setRTPredLouise(double rtPredLouise) {
        this.rtPredLouise = rtPredLouise;
    }

}



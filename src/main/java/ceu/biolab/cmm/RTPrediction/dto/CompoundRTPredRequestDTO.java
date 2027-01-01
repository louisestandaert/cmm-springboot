package ceu.biolab.cmm.RTPrediction.dto;


import ceu.biolab.cmm.shared.domain.compound.Compound;
import lombok.Data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Data
public class CompoundRTPredRequestDTO {
    private List<String> smilesList;
    private String chromatographicCondition;
    private List<Compound> compounds;

    public CompoundRTPredRequestDTO(String chromatographicCondition, List<Compound> compounds) {
        this.chromatographicCondition = chromatographicCondition;
        this.compounds = compounds;
        //this.smilesList = buildSmilesList(compounds);
    }


    //creo que este metodo no me hace falta porque esta puesto dentro de mis services.
    /*private List<String> buildSmilesList(List<Compound> compounds) {
        if (compounds == null || compounds.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> list = new ArrayList<>(compounds.size());
        for (Compound compound : compounds) {
            String smiles = (compound != null) ? compound.getSmiles() : null;
            list.add(smiles != null ? smiles : "");
        }
        return list;
    }*/

}




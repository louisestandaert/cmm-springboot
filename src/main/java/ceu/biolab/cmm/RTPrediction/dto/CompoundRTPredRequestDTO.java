package ceu.biolab.cmm.RTPrediction.dto;

import ceu.biolab.cmm.msSearch.dto.CompoundBatchSearchRequestDTO;
import com.github.javaparser.quality.NotNull;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class CompoundRTPredRequestDTO {


    @Valid
    private CompoundBatchSearchRequestDTO batchSearch;
    private String chromatographicCondition;


    public CompoundRTPredRequestDTO( CompoundBatchSearchRequestDTO batchSearch, String chromatographicCondition){
        this.batchSearch = batchSearch;
        this.chromatographicCondition = chromatographicCondition;
    }



}




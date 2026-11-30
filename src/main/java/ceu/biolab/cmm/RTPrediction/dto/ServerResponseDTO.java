package ceu.biolab.cmm.RTPrediction.dto;
import lombok.Data;

import java.util.List;


@Data
public class ServerResponseDTO {
    private final List<Double> retention_time;
}

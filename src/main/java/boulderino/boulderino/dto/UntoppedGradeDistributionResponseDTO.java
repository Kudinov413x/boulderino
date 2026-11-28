package boulderino.boulderino.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UntoppedGradeDistributionResponseDTO {

    private long totalUntopped;
    private long zoneCount;
    private double zoneRate;

    private List<UntoppedGradeDistributionDTO> grades;
}

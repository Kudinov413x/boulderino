package boulderino.boulderino.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GradeDistributionResponseDTO {

    private long totalTops;

    private List<GradeDistributionDTO> grades;
}

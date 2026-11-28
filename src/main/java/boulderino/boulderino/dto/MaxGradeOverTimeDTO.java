package boulderino.boulderino.dto;

import boulderino.boulderino.entity.Grade;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MaxGradeOverTimeDTO {

    private LocalDate date;

    private Grade maxGrade;
}

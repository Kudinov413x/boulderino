package boulderino.boulderino.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SessionUpdateDTO {

    private String name;
    private LocalDate date;
    private String location;
}

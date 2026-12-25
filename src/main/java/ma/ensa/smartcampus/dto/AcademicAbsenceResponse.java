package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AcademicAbsenceResponse {
    private Integer session;
    private Integer course;
    private String title;
    private LocalDate date;
    private String status;
}

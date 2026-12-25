package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AcademicGradeEntryResponse {
    private AcademicGradeValuesResponse grades;
    private String title;
    private String name;
    private String groupe;
    private Integer absent;
    private Integer justified;
    private BigDecimal courseAverage;
    private BigDecimal semesterAverage;
}

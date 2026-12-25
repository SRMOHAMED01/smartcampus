package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AcademicGradeValuesResponse {
    private Integer course;
    private Integer student;
    private BigDecimal cc;
    private BigDecimal tp;
    private BigDecimal exam;
    private BigDecimal result;
}

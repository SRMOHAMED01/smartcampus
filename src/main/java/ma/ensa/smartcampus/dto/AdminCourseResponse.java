package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class AdminCourseResponse {
    private Integer id;
    private String intitule;
    private String code;
    private String filiere;
    private String semestre;
    private Integer teacherId;
    private String teacher;
}

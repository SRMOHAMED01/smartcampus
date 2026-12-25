package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class AdminCreatedResponse {
    private Integer id;
    private String name;
    private String title;
    private String day;
    private String date;
    private String room;
    private Boolean active;
    private Integer academicYearId;
    private Integer programId;
}

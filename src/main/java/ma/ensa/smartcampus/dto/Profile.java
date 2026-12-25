package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.ensa.smartcampus.model.RoleEnum;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Profile {
    private int id;
    private String name;
    private RoleEnum role;
    private String program;
    private String group;
    private LocalDateTime now;
}

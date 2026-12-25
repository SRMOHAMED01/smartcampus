package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.ensa.smartcampus.model.RoleEnum;

@Data @NoArgsConstructor @AllArgsConstructor
public class AdminUserResponse {
    private Integer id;
    private String email;
    private RoleEnum role;
    private String nom;
    private String prenom;
    private String filiere;
    private String groupe;
    private boolean active;
}

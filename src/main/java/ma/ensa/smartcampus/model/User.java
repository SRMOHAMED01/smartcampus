package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "users")
@Getter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String email;
    private String password;
    @Enumerated(EnumType.STRING)
    private Role role;
    private String nom;
    private String prenom;
    private String filiere;
    private String groupe;

    public String fullName() {
        return prenom == null || nom == null ? email : prenom + " " + nom;
    }
}

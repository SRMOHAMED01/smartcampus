package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String email;
    private String password;
    @Enumerated(EnumType.STRING)
    private RoleEnum role;
    private String nom;
    private String prenom;
    private String filiere;
    private String groupe;
    @Version
    private long sessionVersion;
    private boolean active = true;
    @Column(name = "failed_attempts")
    private int failedAttempts;
    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    public String fullName() {
        return prenom == null || nom == null ? email : prenom + " " + nom;
    }
}

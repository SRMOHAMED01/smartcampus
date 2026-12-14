package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name = "inscriptions")
@Getter
public class Enrollment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cours_id")
    private Course course;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "etudiant_id")
    private User student;
}

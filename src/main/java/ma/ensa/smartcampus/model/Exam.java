package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "examens")
@Getter
@Setter
public class Exam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cours_id")
    private Course course;
    private String filiere;
    private String groupe;
    private LocalDate dateExamen;
    private LocalTime heureDebut;
    private LocalTime heureFin;
    private String salle;
    private String typeExamen;
}

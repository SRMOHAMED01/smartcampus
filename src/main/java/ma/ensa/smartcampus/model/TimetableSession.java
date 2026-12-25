package ma.ensa.smartcampus.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalTime;

@Entity
@Table(name = "emploi_du_temps")
@Getter
@Setter
public class TimetableSession {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cours_id")
    private Course course;
    private String jour;
    private LocalTime heureDebut;
    private LocalTime heureFin;
    private String salle;
    private String typeSeance;
    private String groupe;
}

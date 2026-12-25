package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AcademicWeekEntryResponse {
    private Integer id;
    private String jour;
    private String heure_debut;
    private String heure_fin;
    private String salle;
    private String type_seance;
    private String groupe;
    private String intitule;
    private String filiere;
    private String prof;
    private String status;
    private Integer student;
    private String name;
    private String classe;
    private String date;
    private String debut;
    private String fin;
    private boolean started;
}

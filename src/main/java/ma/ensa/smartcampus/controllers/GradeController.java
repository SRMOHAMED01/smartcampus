package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class GradeController {
    private final JdbcTemplate jdbc;

    @GetMapping("/grades")
    public List<Map<String, Object>> grades(@AuthenticationPrincipal CampusPrincipal user) {
        List<Map<String, Object>> source;
        if (user.getRole().name().equals("PROFESSEUR")) {
            source = jdbc.queryForList("""
                    SELECT c.id AS course, c.intitule AS title,
                           u.id AS student, u.nom, u.prenom, u.groupe,
                           n.note_cc AS cc, n.note_tp AS tp, n.note_examen AS exam,
                           n.note_finale AS result,
                           COALESCE(SUM(CASE WHEN a.status = 'Absent' THEN 1 ELSE 0 END), 0) AS absent,
                           COALESCE(SUM(CASE WHEN a.status = 'Justifié' THEN 1 ELSE 0 END), 0) AS justified
                    FROM cours c
                    JOIN inscriptions i ON i.cours_id = c.id
                    JOIN users u ON u.id = i.etudiant_id
                    LEFT JOIN notes n ON n.cours_id = c.id AND n.etudiant_id = u.id
                    LEFT JOIN emploi_du_temps edt ON edt.cours_id = c.id
                    LEFT JOIN attendance a ON a.session_id = edt.id AND a.student_id = u.id
                    WHERE c.prof_id = ?
                    GROUP BY c.id, c.intitule, u.id, u.nom, u.prenom, u.groupe,
                             n.note_cc, n.note_tp, n.note_examen, n.note_finale
                    ORDER BY c.intitule, u.nom, u.prenom
                    """, user.getId());
        } else if (user.getRole().name().equals("ETUDIANT")) {
            source = jdbc.queryForList("""
                    SELECT c.id AS course, c.intitule AS title,
                           u.id AS student, u.nom, u.prenom, u.groupe,
                           n.note_cc AS cc, n.note_tp AS tp, n.note_examen AS exam,
                           n.note_finale AS result,
                           COALESCE(SUM(CASE WHEN a.status = 'Absent' THEN 1 ELSE 0 END), 0) AS absent,
                           COALESCE(SUM(CASE WHEN a.status = 'Justifié' THEN 1 ELSE 0 END), 0) AS justified
                    FROM inscriptions i
                    JOIN cours c ON c.id = i.cours_id
                    JOIN users u ON u.id = i.etudiant_id
                    LEFT JOIN notes n ON n.cours_id = c.id AND n.etudiant_id = u.id
                    LEFT JOIN emploi_du_temps edt ON edt.cours_id = c.id
                    LEFT JOIN attendance a ON a.session_id = edt.id AND a.student_id = u.id
                    WHERE i.etudiant_id = ?
                    GROUP BY c.id, c.intitule, u.id, u.nom, u.prenom, u.groupe,
                             n.note_cc, n.note_tp, n.note_examen, n.note_finale
                    ORDER BY c.intitule
                    """, user.getId());
        } else {
            return List.of();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : source) {
            Map<String, Object> grades = new LinkedHashMap<>();
            grades.put("course", row.get("course"));
            grades.put("student", row.get("student"));
            grades.put("cc", row.get("cc"));
            grades.put("tp", row.get("tp"));
            grades.put("exam", row.get("exam"));
            grades.put("result", row.get("result"));

            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("grades", grades);
            entry.put("title", row.get("title"));
            entry.put("name", row.get("prenom") + " " + row.get("nom"));
            entry.put("groupe", row.get("groupe"));
            entry.put("absent", row.get("absent"));
            entry.put("justified", row.get("justified"));
            result.add(entry);
        }
        return result;
    }

    @PostMapping("/grades")
    public Map<String, String> save(@AuthenticationPrincipal CampusPrincipal user,
                                    @RequestBody Map<String, Object> body) {
        if (!user.getRole().name().equals("PROFESSEUR")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux professeurs.");
        }
        int course = toInt(body.get("course"));
        int student = toInt(body.get("student"));

        Integer allowed = jdbc.queryForObject("""
                SELECT COUNT(*) FROM cours c
                JOIN inscriptions i ON i.cours_id = c.id
                WHERE c.id = ? AND c.prof_id = ? AND i.etudiant_id = ?
                """, Integer.class, course, user.getId(), student);
        if (allowed == null || allowed == 0) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cette note ne vous appartient pas.");
        }

        BigDecimal cc = grade(body.get("cc"));
        BigDecimal tp = grade(body.get("tp"));
        BigDecimal exam = grade(body.get("exam"));
        BigDecimal result = grade(body.get("result"));

        jdbc.update("""
                INSERT INTO notes(etudiant_id, cours_id, note_cc, note_tp, note_examen, note_finale)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (etudiant_id, cours_id)
                DO UPDATE SET note_cc = EXCLUDED.note_cc, note_tp = EXCLUDED.note_tp,
                              note_examen = EXCLUDED.note_examen, note_finale = EXCLUDED.note_finale
                """, student, course, cc, tp, exam, result);
        return Map.of("message", "Notes enregistrées.");
    }

    private BigDecimal grade(Object value) {
        try {
            BigDecimal valueNumber = new BigDecimal(Objects.toString(value));
            if (valueNumber.signum() < 0 || valueNumber.compareTo(new BigDecimal("20")) > 0) {
                throw ApiException.invalid("Chaque note doit être comprise entre 0 et 20.");
            }
            if (valueNumber.scale() > 2) throw ApiException.invalid("Maximum deux décimales.");
            return valueNumber;
        } catch (ApiException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw ApiException.invalid("Note invalide.");
        }
    }

    private int toInt(Object value) {
        try {
            return Integer.parseInt(Objects.toString(value));
        } catch (RuntimeException ex) {
            throw ApiException.invalid("Identifiant invalide.");
        }
    }
}

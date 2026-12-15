package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.sql.Time;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class WeekController {
    private final JdbcTemplate jdbc;
    private final Clock clock;

    @GetMapping("/week/{offset}")
    public List<Map<String, Object>> week(@AuthenticationPrincipal CampusPrincipal user,
                                          @PathVariable int offset) {
        if (offset < -52 || offset > 52) throw ApiException.invalid("Semaine hors limites.");

        LocalDate monday = LocalDateTime.now(clock).toLocalDate()
                .minusDays((LocalDateTime.now(clock).getDayOfWeek().getValue() - 1) % 7)
                .plusDays((long) offset * 7);
        List<Map<String, Object>> rows = new ArrayList<>();

        if (user.getRole().name().equals("PROFESSEUR")) {
            rows.addAll(jdbc.queryForList("""
                    SELECT edt.id, edt.jour, edt.heure_debut, edt.heure_fin, edt.salle,
                           edt.type_seance, edt.groupe, c.intitule, c.filiere,
                           u.id AS student, u.nom, u.prenom, u.groupe AS classe, a.status
                    FROM emploi_du_temps edt
                    JOIN cours c ON c.id = edt.cours_id
                    JOIN inscriptions i ON i.cours_id = c.id
                    JOIN users u ON u.id = i.etudiant_id
                    LEFT JOIN attendance a
                      ON a.session_id = edt.id AND a.student_id = u.id
                    WHERE c.prof_id = ?
                      AND (edt.groupe IS NULL OR edt.groupe = u.groupe)
                    ORDER BY edt.jour, edt.heure_debut, u.nom, u.prenom
                    """, user.getId()));
        } else if (user.getRole().name().equals("ETUDIANT")) {
            rows.addAll(jdbc.queryForList("""
                    SELECT edt.id, edt.jour, edt.heure_debut, edt.heure_fin, edt.salle,
                           edt.type_seance, edt.groupe, c.intitule, c.filiere,
                           p.prenom || ' ' || p.nom AS prof, a.status
                    FROM emploi_du_temps edt
                    JOIN cours c ON c.id = edt.cours_id
                    JOIN inscriptions i ON i.cours_id = c.id
                    LEFT JOIN users p ON p.id = c.prof_id
                    LEFT JOIN attendance a
                      ON a.session_id = edt.id AND a.student_id = i.etudiant_id
                    WHERE i.etudiant_id = ?
                      AND (edt.groupe IS NULL OR edt.groupe = ?)
                    ORDER BY edt.jour, edt.heure_debut
                    """, user.getId(), user.getGroup()));
        } else {
            rows.addAll(jdbc.queryForList("""
                    SELECT edt.id, edt.jour, edt.heure_debut, edt.heure_fin, edt.salle,
                           edt.type_seance, edt.groupe, c.intitule, c.filiere,
                           p.prenom || ' ' || p.nom AS prof
                    FROM emploi_du_temps edt
                    JOIN cours c ON c.id = edt.cours_id
                    LEFT JOIN users p ON p.id = c.prof_id
                    ORDER BY edt.jour, edt.heure_debut
                    """));
        }

        Map<String, Integer> days = Map.of(
                "LUNDI", 0, "MARDI", 1, "MERCREDI", 2,
                "JEUDI", 3, "VENDREDI", 4, "SAMEDI", 5);
        List<Map<String, Object>> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now(clock);

        for (Map<String, Object> row : rows) {
            String jour = String.valueOf(row.get("jour"));
            Integer dayOffset = days.get(jour);
            if (dayOffset == null) continue;

            LocalDate date = monday.plusDays(dayOffset);
            LocalTime debut = ((Time) row.get("heure_debut")).toLocalTime();
            LocalTime fin = ((Time) row.get("heure_fin")).toLocalTime();
            Map<String, Object> item = new LinkedHashMap<>(row);
            item.put("date", date.toString());
            item.put("debut", debut.format(DateTimeFormatter.ofPattern("HH:mm")));
            item.put("fin", fin.format(DateTimeFormatter.ofPattern("HH:mm")));
            item.put("started", !LocalDateTime.of(date, debut).isAfter(now));

            if (user.getRole().name().equals("PROFESSEUR")) {
                item.put("name", ((String) row.get("prenom")) + " " + row.get("nom"));
            }
            result.add(item);
        }
        return result;
    }

    @PostMapping("/attendance")
    public Map<String, String> attendance(@AuthenticationPrincipal CampusPrincipal user,
                                          @RequestBody Map<String, Object> body) {
        if (!user.getRole().name().equals("PROFESSEUR")) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux professeurs.");
        }
        int sessionId = toInt(body.get("session"));
        int studentId = toInt(body.get("student"));
        String status = Objects.toString(body.get("status"), "");
        if (!List.of("Présent", "Absent", "Justifié").contains(status)) {
            throw ApiException.invalid("Statut d'appel invalide.");
        }
        LocalDate heldOn;
        try {
            heldOn = LocalDate.parse(Objects.toString(body.get("date"), ""));
        } catch (RuntimeException ex) {
            throw ApiException.invalid("Date invalide.");
        }

        Integer allowed = jdbc.queryForObject("""
                SELECT COUNT(*) FROM emploi_du_temps edt
                JOIN cours c ON c.id = edt.cours_id
                JOIN inscriptions i ON i.cours_id = c.id
                WHERE edt.id = ? AND c.prof_id = ? AND i.etudiant_id = ?
                """, Integer.class, sessionId, user.getId(), studentId);
        if (allowed == null || allowed == 0) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cette présence ne vous appartient pas.");
        }

        jdbc.update("""
                INSERT INTO attendance(session_id, student_id, held_on, status)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (session_id, student_id, held_on)
                DO UPDATE SET status = EXCLUDED.status
                """, sessionId, studentId, heldOn, status);
        return Map.of("message", "Présence enregistrée.");
    }

    private int toInt(Object value) {
        try {
            return Integer.parseInt(Objects.toString(value));
        } catch (RuntimeException ex) {
            throw ApiException.invalid("Identifiant invalide.");
        }
    }
}

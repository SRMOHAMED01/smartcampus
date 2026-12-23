package ma.ensa.smartcampus.academics;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class AttendanceRepository {
    private final JdbcTemplate jdbc;

    public record Mark(int session, int student, LocalDate date, String status) {}

    private static final String SESSIONS = """
            FROM emploi_du_temps e JOIN cours c ON c.id=e.cours_id
            CROSS JOIN LATERAL (SELECT array_position(
                ARRAY['LUNDI','MARDI','MERCREDI','JEUDI','VENDREDI','SAMEDI'], e.jour::text) AS dow) weekday
            """;
    private static final String ROSTER = """
            users s ON s.role='ETUDIANT' AND EXISTS (
                SELECT 1 FROM inscriptions i WHERE i.etudiant_id=s.id AND i.cours_id=c.id
            )
                AND (e.groupe IS NULL OR s.groupe=e.groupe)
            """;

    public List<Map<String, Object>> week(int user, LocalDate day) {
        String sql = """
                SELECT e.id, d::text AS date, e.jour, e.salle, e.type_seance,
                    to_char(e.heure_debut,'HH24:MI') AS debut, to_char(e.heure_fin,'HH24:MI') AS fin,
                    c.intitule, c.filiere, e.groupe, concat_ws(' ',p.prenom,p.nom) AS prof,
                    s.id AS student, concat_ws(' ',s.prenom,s.nom) AS name, s.groupe AS classe, a.status,
                    (d + e.heure_debut <= now() AT TIME ZONE 'Africa/Casablanca') AS started
                """ + SESSIONS + """
                CROSS JOIN LATERAL (SELECT ?::date + (dow-1) AS d) occurrence
                JOIN users viewer ON viewer.id=?
                LEFT JOIN users p ON p.id=c.prof_id
                LEFT JOIN
                """ + ROSTER + """
                    AND (viewer.role='PROFESSEUR' OR s.id=viewer.id)
                LEFT JOIN attendance a ON a.session_id=e.id AND a.student_id=s.id AND a.held_on=d
                WHERE viewer.role='ADMINISTRATEUR' OR (viewer.role='ETUDIANT' AND s.id=viewer.id)
                   OR (viewer.role='PROFESSEUR' AND c.prof_id=viewer.id)
                ORDER BY dow,e.heure_debut,e.id,s.groupe,s.nom,s.prenom
                """;
        return jdbc.queryForList(sql, day.with(DayOfWeek.MONDAY), user);
    }

    public boolean save(int teacher, Mark mark) {
        String sql = """
                INSERT INTO attendance(session_id,student_id,held_on,status)
                SELECT e.id,s.id,d,?
                """ + SESSIONS + " JOIN " + ROSTER + """
                CROSS JOIN (SELECT ?::date AS d) occurrence
                JOIN users p ON p.id=c.prof_id AND p.role='PROFESSEUR'
                WHERE p.id=? AND e.id=? AND s.id=? AND extract(isodow FROM d)=dow
                  AND d + e.heure_debut <= now() AT TIME ZONE 'Africa/Casablanca'
                ON CONFLICT(session_id,student_id,held_on) DO UPDATE SET status=excluded.status
                """;
        return jdbc.update(sql, mark.status(), mark.date(), teacher, mark.session(), mark.student()) == 1;
    }
}

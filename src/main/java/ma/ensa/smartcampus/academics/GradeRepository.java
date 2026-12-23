package ma.ensa.smartcampus.academics;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class GradeRepository {
    private final JdbcTemplate jdbc;

    public record Grades(int course, int student, BigDecimal cc, BigDecimal tp,
                         BigDecimal exam, BigDecimal result) {}
    public record Entry(String title, String name, String groupe, Grades grades, int absent, int justified) {}

    private static final String ROSTER = """
            FROM cours c JOIN users s ON s.role='ETUDIANT' AND EXISTS (
                SELECT 1 FROM inscriptions i WHERE i.etudiant_id=s.id AND i.cours_id=c.id
            )
            JOIN users viewer ON viewer.id=?
            """;
    private static final String HAS_SESSION = """
            EXISTS (SELECT 1 FROM emploi_du_temps e WHERE e.cours_id=c.id
                AND (e.groupe IS NULL OR e.groupe=s.groupe))
            """;

    public List<Entry> read(int user) {
        String sql = """
                SELECT c.id,s.id,c.intitule,concat_ws(' ',s.prenom,s.nom),s.groupe,
                    n.note_cc,n.note_tp,n.note_examen,n.note_finale,counts.absent,counts.justified
                """ + ROSTER + """
                LEFT JOIN notes n ON n.cours_id=c.id AND n.etudiant_id=s.id
                CROSS JOIN LATERAL (
                    SELECT count(*) FILTER (WHERE a.status='Absent') AS absent,
                           count(*) FILTER (WHERE a.status='Justifié') AS justified
                    FROM attendance a JOIN emploi_du_temps e ON e.id=a.session_id
                    WHERE e.cours_id=c.id AND a.student_id=s.id
                ) counts
                WHERE ((viewer.role='PROFESSEUR' AND viewer.id=c.prof_id)
                    OR (viewer.role='ETUDIANT' AND viewer.id=s.id)) AND
                """ + HAS_SESSION + " ORDER BY c.intitule,s.groupe,s.nom,s.prenom";
        return jdbc.query(sql, (rs, index) -> {
            var grades = new Grades(rs.getInt(1), rs.getInt(2), rs.getBigDecimal(6),
                    rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getBigDecimal(9));
            return new Entry(rs.getString(3), rs.getString(4), rs.getString(5),
                    grades, rs.getInt(10), rs.getInt(11));
        }, user);
    }

    public boolean save(int teacher, Grades g) {
        String sql = """
                INSERT INTO notes(cours_id,etudiant_id,note_cc,note_tp,note_examen,note_finale)
                SELECT c.id,s.id,?,?,?,?
                """ + ROSTER + """
                WHERE viewer.role='PROFESSEUR' AND viewer.id=c.prof_id AND c.id=? AND s.id=? AND
                """ + HAS_SESSION + """
                ON CONFLICT(etudiant_id,cours_id) DO UPDATE SET note_cc=excluded.note_cc,
                    note_tp=excluded.note_tp,note_examen=excluded.note_examen,note_finale=excluded.note_finale
                """;
        return jdbc.update(sql, g.cc(), g.tp(), g.exam(), g.result(), teacher, g.course(), g.student()) == 1;
    }
}

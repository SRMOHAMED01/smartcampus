package ma.ensa.smartcampus.controllers;

import java.math.BigDecimal;
import ma.ensa.smartcampus.util.DBUtil;
import java.util.ArrayList;
import java.sql.SQLException;

public final class GradeController extends AcademicController {
    record Grades(int course, int student, BigDecimal cc, BigDecimal tp,
                  BigDecimal exam, BigDecimal result) {}
    record Entry(String title, String name, String groupe, Grades grades, int absent, int justified) {}

    private static final String ROSTER = """
            FROM cours c JOIN users s ON s.role='ETUDIANT' AND EXISTS (
                SELECT 1 FROM inscriptions i WHERE i.etudiant_id=s.id AND i.cours_id=c.id
            )
            JOIN users viewer ON viewer.id=?
            """;
    private static final String ENROLLED = """
            EXISTS (SELECT 1 FROM emploi_du_temps e WHERE e.cours_id=c.id
                AND (e.groupe IS NULL OR e.groupe=s.groupe))
            """;

    @Override String endpoint() { return "/api/v1/grades"; }

    @Override Object read(int user, String path) throws SQLException {
        if (!path.equals(endpoint())) return null;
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
                """ + ENROLLED + " ORDER BY c.intitule,s.groupe,s.nom,s.prenom";
        var entries = new ArrayList<Entry>();
        try (var db = DBUtil.getConnection(); var ps = db.prepareStatement(sql)) {
            ps.setInt(1, user);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    var grades = new Grades(rs.getInt(1), rs.getInt(2), rs.getBigDecimal(6),
                            rs.getBigDecimal(7), rs.getBigDecimal(8), rs.getBigDecimal(9));
                    entries.add(new Entry(rs.getString(3), rs.getString(4), rs.getString(5),
                            grades, rs.getInt(10), rs.getInt(11)));
                }
            }
        }
        return entries;
    }

    private static boolean valid(BigDecimal value) {
        return value != null && value.signum() >= 0 && value.compareTo(BigDecimal.valueOf(20)) <= 0
                && value.scale() <= 2 && value.scale() >= -2;
    }

    @Override boolean save(int teacher, String body) throws SQLException {
        Grades g = parse(body, Grades.class);
        if (g == null || !valid(g.cc) || !valid(g.tp) || !valid(g.exam) || !valid(g.result)) return false;
        String sql = """
                INSERT INTO notes(cours_id,etudiant_id,note_cc,note_tp,note_examen,note_finale)
                SELECT c.id,s.id,?,?,?,?
                """ + ROSTER + """
                WHERE viewer.role='PROFESSEUR' AND viewer.id=c.prof_id AND c.id=? AND s.id=? AND
                """ + ENROLLED + """
                ON CONFLICT(etudiant_id,cours_id) DO UPDATE SET note_cc=excluded.note_cc,
                    note_tp=excluded.note_tp,note_examen=excluded.note_examen,note_finale=excluded.note_finale
                """;
        try (var db = DBUtil.getConnection(); var ps = db.prepareStatement(sql)) {
            ps.setBigDecimal(1,g.cc);
            ps.setBigDecimal(2,g.tp);
            ps.setBigDecimal(3,g.exam);
            ps.setBigDecimal(4,g.result);
            ps.setInt(5,teacher);
            ps.setInt(6,g.course);
            ps.setInt(7,g.student);
            return ps.executeUpdate()==1;
        }
    }
}

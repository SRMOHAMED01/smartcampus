package ma.ensa.smartcampus.controllers;

import ma.ensa.smartcampus.rooms.BookingWindow;

import ma.ensa.smartcampus.util.DBUtil;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;

public final class AttendanceController extends AcademicController {
    @Override String endpoint() { return "/api/v1/attendance"; }

    @Override Object read(int user, String path) throws SQLException {
        if (!path.matches("/api/v1/week/-?[0-9]{1,2}")) return null;
        int offset = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
        return week(user, BookingWindow.current().today().plusWeeks(offset));
    }

    record Mark(int session, int student, String date, String status) {}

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

    static List<Map<String,Object>> week(int user, LocalDate day) throws SQLException {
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
        var rows = new ArrayList<Map<String,Object>>();
        try (var db = DBUtil.getConnection(); var ps = db.prepareStatement(sql)) {
            var monday = day.with(java.time.DayOfWeek.MONDAY);
            ps.setObject(1, monday);
            ps.setInt(2, user);
            try (var rs = ps.executeQuery()) {
                var meta = rs.getMetaData();
                while (rs.next()) {
                    var row = new HashMap<String,Object>();
                    for (int i=1; i<=meta.getColumnCount(); i++)
                        row.put(meta.getColumnLabel(i), rs.getObject(i));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    @Override boolean save(int teacher, String body) throws SQLException {
        Mark mark = parse(body, Mark.class);
        if (mark == null || mark.date == null || mark.status == null ||
                !Set.of("Présent","Absent","Justifié").contains(mark.status)) return false;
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
        try (var db = DBUtil.getConnection(); var ps = db.prepareStatement(sql)) {
            ps.setString(1, mark.status);
            ps.setObject(2, LocalDate.parse(mark.date));
            ps.setInt(3, teacher);
            ps.setInt(4, mark.session);
            ps.setInt(5, mark.student);
            return ps.executeUpdate()==1;
        }
    }
}

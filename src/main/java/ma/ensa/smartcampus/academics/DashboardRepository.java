package ma.ensa.smartcampus.academics;

import ma.ensa.smartcampus.model.User;
import ma.ensa.smartcampus.util.DBUtil;
import ma.ensa.smartcampus.util.Rows;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class DashboardRepository {
    public Map<String, List<Map<String, Object>>> load(User user) throws SQLException {
        boolean admin = user.isAdmin();
        boolean teacher = user.isTeacher();
        var data = new LinkedHashMap<String, List<Map<String, Object>>>();
        try (var db = DBUtil.getConnection()) {
            data.put("announcements", Rows.query(db, """
                    SELECT a.id, a.titre, a.contenu, a.cible, a.date_creation::date::text AS date,
                           concat_ws(' ', u.prenom, u.nom) AS auteur
                    FROM annonces a LEFT JOIN users u ON u.id=a.auteur_id
                    WHERE ? OR a.cible IN ('TOUS', ?)
                    ORDER BY a.date_creation DESC, a.id DESC LIMIT 10
                    """, admin, user.role()));

            data.put("courses", Rows.query(db, """
                    SELECT c.id, c.code, c.intitule, c.filiere, c.semestre,
                           concat_ws(' ', u.prenom, u.nom) AS prof
                    FROM cours c LEFT JOIN users u ON u.id=c.prof_id
                    WHERE ? OR (? AND c.prof_id=?) OR (? AND EXISTS (
                        SELECT FROM inscriptions i WHERE i.cours_id=c.id AND i.etudiant_id=?
                    ))
                    ORDER BY c.intitule
                    """, admin, teacher, user.id(), user.isStudent(), user.id()));

            data.put("exams", Rows.query(db, """
                    SELECT e.id, c.intitule, c.code, e.type_examen AS type, e.date_examen::text AS date,
                           to_char(e.heure_debut,'HH24:MI') AS debut, to_char(e.heure_fin,'HH24:MI') AS fin,
                           e.salle, e.filiere, e.groupe
                    FROM examens e JOIN cours c ON c.id=e.cours_id
                    WHERE ? OR (? AND c.prof_id=?) OR (? AND EXISTS (
                        SELECT FROM inscriptions i JOIN users s ON s.id=i.etudiant_id
                        WHERE i.cours_id=c.id AND i.etudiant_id=? AND (e.groupe IS NULL OR s.groupe=e.groupe)
                    ))
                    ORDER BY e.date_examen, e.heure_debut
                    """, admin, teacher, user.id(), user.isStudent(), user.id()));

            if (admin || teacher) {
                data.put("meetings", Rows.query(db, """
                        SELECT r.id, r.titre, r.description, r.participants, r.date_reunion::text AS date,
                               to_char(r.heure_debut,'HH24:MI') AS debut, to_char(r.heure_fin,'HH24:MI') AS fin,
                               r.salle, concat_ws(' ', u.prenom, u.nom) AS prof
                        FROM reunions r JOIN users u ON u.id=r.prof_id
                        WHERE ? OR r.prof_id=? ORDER BY r.date_reunion, r.heure_debut
                        """, admin, user.id()));
            }
            if (admin) {
                data.put("users", Rows.query(db, """
                        SELECT id, concat_ws(' ', prenom, nom) AS name, email, role, filiere, groupe
                        FROM users ORDER BY role, nom, prenom
                        """));
            }
        }
        return data;
    }
}

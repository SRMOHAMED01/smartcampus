package ma.ensa.smartcampus.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DBUtil {
    private DBUtil() {}

    public static Connection getConnection() throws SQLException {
        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String pass = System.getenv("DB_PASSWORD");
        if (url == null && user == null && pass == null) {
            return DriverManager.getConnection("jdbc:postgresql://localhost:5433/smartcampus",
                    "smartcampus", "smartcampus");
        }
        if (url == null || user == null || pass == null) {
            throw new SQLException("Set DB_URL, DB_USER and DB_PASSWORD together.", "08001");
        }
        return DriverManager.getConnection(url, user, pass);
    }

    public static void checkReady() throws SQLException {
        try (var db = getConnection();
             var ps = db.prepareStatement("""
                     SELECT e.groupe FROM users, cours, inscriptions, emploi_du_temps e, attendance,
                     notes, examens, reunions, annonces, study_rooms, room_bookings LIMIT 0
                     """)) {
            ps.execute();
        }
    }
}

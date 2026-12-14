package ma.ensa.smartcampus.auth;

import ma.ensa.smartcampus.model.User;
import ma.ensa.smartcampus.util.DBUtil;

import java.sql.SQLException;
import java.util.Locale;

public final class AuthService {
    @FunctionalInterface
    interface Accounts {
        User find(String email, String password) throws SQLException;
    }

    private final Accounts accounts;

    public AuthService() {
        this(AuthService::lookup);
    }

    AuthService(Accounts accounts) {
        this.accounts = accounts;
    }

    public User authenticate(String email, String password) throws SQLException {
        if (email == null || password == null || password.isBlank()) return null;
        String address = email.strip().toLowerCase(Locale.ROOT);
        if (address.length() > 255 || !address.matches("^[a-z0-9_.+-]+@usms[.]ac[.]ma$")) return null;
        return accounts.find(address, password);
    }

    private static User lookup(String email, String password) throws SQLException {
        String sql = """
                SELECT id, email, role, nom, prenom, filiere, groupe
                FROM users WHERE lower(email) = ? AND password = ?
                AND role IN ('ETUDIANT','PROFESSEUR','ADMINISTRATEUR')
                """;
        try (var conn = DBUtil.getConnection(); var ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (var rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new User(rs.getInt("id"), rs.getString("email"), rs.getString("role"),
                        rs.getString("nom"), rs.getString("prenom"), rs.getString("filiere"),
                        rs.getString("groupe"));
            }
        }
    }
}

package ma.ensa.smartcampus.auth;

import ma.ensa.smartcampus.model.User;
import ma.ensa.smartcampus.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AuthService {
    
    public User authenticate(String email, String password) throws SQLException {
        if (email == null || password == null || !email.endsWith("@usms.ac.ma")) {
            return null;
        }
        
        String sql = "SELECT id, email, role, nom, prenom, filiere, groupe FROM users WHERE email = ? AND password = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User user = new User(
                        rs.getInt("id"),
                        rs.getString("email"),
                        rs.getString("role"),
                        rs.getString("nom"),
                        rs.getString("prenom"),
                        rs.getString("filiere"),
                        rs.getString("groupe")
                    );
                    return user;
                }
            }
            return null;
        }
    }
}

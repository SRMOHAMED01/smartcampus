package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class V3__HashPasswords extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws Exception {
        var db = context.getConnection();
        var encoder = new BCryptPasswordEncoder(11);
        try (var select = db.prepareStatement("SELECT id, password FROM users FOR UPDATE");
             var update = db.prepareStatement("UPDATE users SET password=? WHERE id=?");
             var rows = select.executeQuery()) {
            while (rows.next()) {
                var value = rows.getString("password");
                if (value.matches("[$]2[aby][$][0-9]{2}[$][./A-Za-z0-9]{53}")) continue;
                update.setString(1, encoder.encode(value));
                update.setInt(2, rows.getInt("id"));
                update.executeUpdate();
            }
        }
    }
}

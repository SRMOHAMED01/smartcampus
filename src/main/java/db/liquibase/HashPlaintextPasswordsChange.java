package db.liquibase;

import liquibase.change.custom.CustomTaskChange;
import liquibase.database.Database;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.CustomChangeException;
import liquibase.exception.SetupException;
import liquibase.exception.ValidationErrors;
import liquibase.resource.ResourceAccessor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class HashPlaintextPasswordsChange implements CustomTaskChange {
    @Override
    public void execute(Database database) throws CustomChangeException {
        var encoder = new BCryptPasswordEncoder(11);
        try {
            var connection = ((JdbcConnection) database.getConnection()).getUnderlyingConnection();
            try (var select = connection.prepareStatement("SELECT id, password FROM users");
                 var update = connection.prepareStatement("UPDATE users SET password=? WHERE id=?");
                 ResultSet rows = select.executeQuery()) {
                while (rows.next()) {
                    String password = rows.getString("password");
                    if (password == null || password.startsWith("$2")) continue;
                    update.setString(1, encoder.encode(password));
                    update.setInt(2, rows.getInt("id"));
                    update.executeUpdate();
                }
            }
        } catch (Exception ex) {
            throw new CustomChangeException("Unable to hash legacy passwords", ex);
        }
    }

    @Override public String getConfirmationMessage() { return "Legacy passwords hashed"; }
    @Override public void setUp() throws SetupException {}
    @Override public void setFileOpener(ResourceAccessor resourceAccessor) {}
    @Override public ValidationErrors validate(Database database) { return new ValidationErrors(); }
}

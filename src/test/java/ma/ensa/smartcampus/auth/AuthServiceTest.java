package ma.ensa.smartcampus.auth;

import ma.ensa.smartcampus.model.User;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {
    private final User student = new User(12, "student@usms.ac.ma", "ETUDIANT", "Test", "Alex", null, null);
    private final AuthService service = new AuthService((email, password) ->
            email.equals(student.email()) && password.equals("Example") ? student : null);

    @Test void returnsMatchingAccount() throws SQLException {
        assertSame(student, service.authenticate(student.email(), "Example"));
    }

    @Test void normalizesEmailOnly() throws SQLException {
        assertSame(student, service.authenticate(" Student@USMS.AC.MA ", "Example"));
        assertNull(service.authenticate(student.email(), " Example "));
    }

    @Test void rejectsUnknownUserAndIncorrectPassword() throws SQLException {
        assertNull(service.authenticate("other@usms.ac.ma", "Example"));
        assertNull(service.authenticate(student.email(), "incorrect"));
    }

    @Test void invalidRequestsSkipLookup() throws SQLException {
        var reject = new AuthService((email, password) -> fail("Unexpected database call"));
        for (String invalid : new String[]{null, "", " ", "@usms.ac.ma", "a@@usms.ac.ma", "student@example.com"}) {
            assertNull(reject.authenticate(invalid, "Example"));
        }
        assertNull(reject.authenticate(student.email(), null));
        assertNull(reject.authenticate(student.email(), "  "));
    }

    @Test void databaseFailureIsPropagatedWithoutFallback() {
        var offline = new AuthService((email, password) -> { throw new SQLException("offline"); });
        assertThrows(SQLException.class, () -> offline.authenticate(student.email(), "Example"));
    }
}

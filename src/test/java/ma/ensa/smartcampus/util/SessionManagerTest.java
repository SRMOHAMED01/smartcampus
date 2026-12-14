package ma.ensa.smartcampus.util;

import ma.ensa.smartcampus.model.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

class SessionManagerTest {
    private final User user = new User(1, "student@usms.ac.ma", "ETUDIANT", "Test", "Alex", null, null);

    @Test void sessionsExpireAfterFourHoursEvenIfRecentlyUsed() {
        var start = Instant.now();
        var id = SessionManager.createSession(user, start);
        var expiry = start.plus(4, ChronoUnit.HOURS);
        assertSame(user, SessionManager.getUser(id, expiry.minusSeconds(1)));
        assertNull(SessionManager.getUser(id, expiry));
        assertNull(SessionManager.getUser(id, start));
    }

    @Test void logoutInvalidatesOnlyTheSelectedSession() {
        var first = SessionManager.createSession(user);
        var second = SessionManager.createSession(user);
        try {
            assertNotEquals(first, second);
            String cookies = "other=one; SESSIONID=" + first + "; theme=light";
            SessionManager.invalidateSession(SessionManager.getSessionIdFromCookie(cookies));
            assertNull(SessionManager.getUser(first));
            assertSame(user, SessionManager.getUser(second));
            assertNull(SessionManager.getSessionIdFromCookie("XSESSIONID=" + second));
        } finally {
            SessionManager.invalidateSession(first);
            SessionManager.invalidateSession(second);
        }
    }
}

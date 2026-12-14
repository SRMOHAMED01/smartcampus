package ma.ensa.smartcampus.util;

import ma.ensa.smartcampus.model.User;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class SessionManager {
    private SessionManager() {}

    private record Session(User user, Instant expires) {}
    private static final Map<String, Session> sessions = new ConcurrentHashMap<>();

    public static String createSession(User user) {
        return createSession(user, Instant.now());
    }

    static String createSession(User user, Instant now) {
        sessions.values().removeIf(s -> !now.isBefore(s.expires()));
        String id = UUID.randomUUID().toString();
        sessions.put(id, new Session(user, now.plus(Duration.ofHours(4))));
        return id;
    }

    public static User getUser(String id) {
        return getUser(id, Instant.now());
    }

    static User getUser(String id, Instant now) {
        if (id == null) return null;
        Session session = sessions.get(id);
        if (session == null) return null;
        if (now.isBefore(session.expires())) return session.user();
        sessions.remove(id, session);
        return null;
    }

    public static void invalidateSession(String id) {
        if (id != null) sessions.remove(id);
    }

    public static String getSessionIdFromCookie(String cookies) {
        if (cookies == null) return null;
        for (String cookie : cookies.split(";")) {
            String[] parts = cookie.trim().split("=", 2);
            if (parts.length == 2 && parts[0].equals("SESSIONID")) return parts[1];
        }
        return null;
    }
}

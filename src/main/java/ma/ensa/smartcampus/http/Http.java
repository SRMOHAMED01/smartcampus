package ma.ensa.smartcampus.http;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import com.sun.net.httpserver.HttpExchange;
import ma.ensa.smartcampus.model.User;
import ma.ensa.smartcampus.util.SessionManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class Http {
    private static final Gson JSON = new GsonBuilder().setStrictness(Strictness.STRICT).create();

    private Http() {}

    public static String sessionId(HttpExchange exchange) {
        return SessionManager.getSessionIdFromCookie(exchange.getRequestHeaders().getFirst("Cookie"));
    }

    public static User user(HttpExchange exchange) {
        User user = SessionManager.getUser(sessionId(exchange));
        if (user == null) throw new HttpError(401, "Connexion requise.");
        if (!user.isStudent() && !user.isTeacher() && !user.isAdmin()) {
            throw new HttpError(403, "Accès refusé.");
        }
        return user;
    }

    public static boolean isCampusRequest(HttpExchange exchange) {
        return "1".equals(exchange.getRequestHeaders().getFirst("X-SmartCampus"));
    }

    public static User writer(HttpExchange exchange) {
        User user = user(exchange);
        if (!isCampusRequest(exchange)) throw new HttpError(403, "Requête refusée.");
        return user;
    }

    public static User teacher(HttpExchange exchange) {
        User user = writer(exchange);
        if (!user.isTeacher()) throw new HttpError(403, "Accès refusé.");
        return user;
    }

    public static String body(HttpExchange exchange, int limit) throws IOException {
        byte[] bytes = exchange.getRequestBody().readNBytes(limit + 1);
        if (bytes.length > limit) throw new HttpError(413, "Requête trop longue.");
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static <T> T readJson(HttpExchange exchange, Class<T> type) throws IOException {
        T value = JSON.fromJson(body(exchange, 1024), type);
        if (value == null) throw new HttpError(400, "Données manquantes.");
        return value;
    }

    public static int pathNumber(HttpExchange exchange) {
        String path = exchange.getRequestURI().getPath();
        return Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
    }

    public static void json(HttpExchange exchange, int status, Object value) throws IOException {
        text(exchange, status, "application/json", JSON.toJson(value));
    }

    public static void text(HttpExchange exchange, int status, String type, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        if ("HEAD".equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Content-Length", Integer.toString(bytes.length));
            exchange.sendResponseHeaders(status, -1);
        } else {
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    public static void redirect(HttpExchange exchange, String path) throws IOException {
        exchange.getResponseHeaders().set("Location", path);
        exchange.sendResponseHeaders(302, -1);
    }
}

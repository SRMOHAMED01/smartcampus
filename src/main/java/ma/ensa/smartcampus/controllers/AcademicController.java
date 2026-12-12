package ma.ensa.smartcampus.controllers;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import ma.ensa.smartcampus.util.SessionManager;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeParseException;
import java.io.IOException;
import java.sql.SQLException;

abstract class AcademicController implements HttpHandler {
    private static final Gson JSON = new Gson();

    abstract Object read(int user, String path) throws SQLException;
    abstract boolean save(int teacher, String body) throws SQLException;
    abstract String endpoint();

    static <T> T parse(String body, Class<T> type) {
        return JSON.fromJson(body, type);
    }

    public final void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            var headers = exchange.getRequestHeaders();
            var user = SessionManager.getUser(SessionManager.getSessionIdFromCookie(headers.getFirst("Cookie")));
            String path = exchange.getRequestURI().getPath();
            try {
                if (user == null) {
                    reply(exchange, 401, "Connexion requise.");
                } else if ("GET".equals(exchange.getRequestMethod())) {
                    Object data = read(user.getId(), path);
                    if (data == null) reply(exchange, 404, "Route inconnue.");
                    else reply(exchange, 200, data);
                } else if (!"POST".equals(exchange.getRequestMethod()) || !endpoint().equals(path)) {
                    reply(exchange, 405, "Méthode refusée.");
                } else if (!"PROFESSEUR".equals(user.getRole()) || !"1".equals(headers.getFirst("X-SmartCampus"))) {
                    reply(exchange, 403, "Accès refusé.");
                } else {
                    byte[] body = exchange.getRequestBody().readNBytes(1025);
                    if (body.length > 1024) reply(exchange, 413, "Requête trop longue.");
                    else if (save(user.getId(), new String(body, StandardCharsets.UTF_8)))
                        reply(exchange, 200, "Enregistré.");
                    else reply(exchange, 400, "Données ou affectation invalides.");
                }
            } catch (JsonParseException | DateTimeParseException | NumberFormatException e) {
                reply(exchange, 400, "Données invalides.");
            } catch (SQLException e) {
                System.err.println("Academic SQLState: " + e.getSQLState());
                reply(exchange, 503, "Service indisponible.");
            }
        }
    }

    private static void reply(HttpExchange exchange, int status, Object value) throws IOException {
        byte[] bytes = JSON.toJson(value).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}

package ma.ensa.smartcampus.rooms;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import ma.ensa.smartcampus.util.SessionManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Set;

public final class RoomHandler implements HttpHandler {
    private static final Gson JSON = new Gson();
    private static final Set<String> ROLES = Set.of("ETUDIANT", "PROFESSEUR", "ADMINISTRATEUR");
    private final RoomRepository repository = new RoomRepository();
    private record Request(int room, String day, int hour) {}

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            var headers = exchange.getRequestHeaders();
            var user = SessionManager.getUser(SessionManager.getSessionIdFromCookie(headers.getFirst("Cookie")));
            if (user == null) {
                reply(exchange, 401, "Connexion requise.");
                return;
            }
            if (!ROLES.contains(user.getRole())) {
                reply(exchange, 403, "Accès refusé.");
                return;
            }
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            var window = BookingWindow.current();
            try {
                if (method.equals("GET") && path.matches("/api/v1/week/-?[0-9]{1,2}")) {
                    int offset = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
                    reply(exchange, 200, Academics.week(user.getId(), window.today().plusWeeks(offset)));
                } else if (method.equals("GET") && path.equals("/api/v1/rooms")) {
                    reply(exchange, 200, Map.of(
                            "name", user.getNomComplet(), "role", user.getRole(),
                            "now", window.now().toString(), "days", BookingWindow.DAYS,
                            "open", BookingWindow.OPEN, "close", BookingWindow.CLOSE,
                            "schedule", repository.schedule(user.getId(), window)));
                } else if (!"1".equals(headers.getFirst("X-SmartCampus"))) {
                    reply(exchange, 403, "Requête refusée.");
                } else if (method.equals("POST") && path.equals("/api/v1/attendance")) {
                    var body = exchange.getRequestBody().readNBytes(1025);
                    var mark = body.length > 1024 ? null :
                            JSON.fromJson(new String(body, StandardCharsets.UTF_8), Academics.Mark.class);
                    if (!user.getRole().equals("PROFESSEUR")) reply(exchange, 403, "Accès refusé.");
                    else if (Academics.save(user.getId(), mark)) reply(exchange, 200, "Appel enregistré.");
                    else reply(exchange, 400, "Séance, étudiant ou statut invalide.");
                } else if (method.equals("POST") && path.equals("/api/v1/bookings")) {
                    reserve(exchange, user.getId(), window);
                } else if (method.equals("DELETE") && path.matches("/api/v1/bookings/[1-9][0-9]*")) {
                    int id = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
                    if (repository.cancel(user.getId(), id, window)) reply(exchange, 200, "Réservation annulée.");
                    else reply(exchange, 404, "Réservation introuvable ou déjà commencée.");
                } else {
                    reply(exchange, 404, "Route inconnue.");
                }
            } catch (JsonParseException | DateTimeParseException | NumberFormatException e) {
                reply(exchange, 400, "Données invalides.");
            } catch (SQLException e) {
                System.err.println("Rooms SQLState: " + e.getSQLState());
                reply(exchange, 503, "Service indisponible.");
            }
        }
    }

    private void reserve(HttpExchange exchange, int user, BookingWindow window) throws IOException, SQLException {
        byte[] body = exchange.getRequestBody().readNBytes(1025);
        if (body.length > 1024) {
            reply(exchange, 413, "Requête trop longue.");
            return;
        }
        Request request = JSON.fromJson(new String(body, StandardCharsets.UTF_8), Request.class);
        if (request == null || request.day == null || request.room < 1
                || !window.allows(LocalDate.parse(request.day), request.hour)) {
            reply(exchange, 400, "Créneau invalide ou déjà commencé.");
        } else if (repository.reserve(user, request.room, LocalDate.parse(request.day), request.hour)) {
            reply(exchange, 201, "Réservation confirmée.");
        } else {
            reply(exchange, 409, "La salle ou votre créneau est déjà réservé.");
        }
    }

    private static void reply(HttpExchange exchange, int status, Object value) throws IOException {
        byte[] bytes = JSON.toJson(value).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
    }
}

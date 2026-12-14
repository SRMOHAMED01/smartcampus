package ma.ensa.smartcampus.controllers;

import com.sun.net.httpserver.HttpExchange;
import ma.ensa.smartcampus.http.Http;
import ma.ensa.smartcampus.http.HttpError;
import ma.ensa.smartcampus.http.Router;
import ma.ensa.smartcampus.rooms.BookingWindow;
import ma.ensa.smartcampus.rooms.RoomRepository;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

public final class RoomController {
    public void registerRoutes(Router router) {
        router.get("/api/v1/rooms", this::list);
        router.post("/api/v1/bookings", this::reserve);
        router.route("/api/v1/bookings/[1-9][0-9]*", "DELETE", this::cancel);
    }

    private final RoomRepository repository = new RoomRepository();
    private record BookingRequest(int room, String day, int hour) {}

    private void list(HttpExchange exchange) throws IOException, SQLException {
        var user = Http.user(exchange);
        var window = BookingWindow.current();
        Http.json(exchange, 200, Map.of(
                "name", user.getNomComplet(), "role", user.role(),
                "now", window.now().toString(), "days", BookingWindow.DAYS,
                "open", BookingWindow.OPEN, "close", BookingWindow.CLOSE,
                "schedule", repository.schedule(user.id(), window)));
    }

    private void reserve(HttpExchange exchange) throws IOException, SQLException {
        var user = Http.writer(exchange);
        var request = Http.readJson(exchange, BookingRequest.class);
        if (request.day == null || request.room < 1) throw new HttpError(400, "Salle ou date invalide.");
        LocalDate day = LocalDate.parse(request.day);
        if (!BookingWindow.current().allows(day, request.hour)) {
            throw new HttpError(400, "Créneau invalide ou déjà commencé.");
        }
        switch (repository.reserve(user.id(), request.room, day, request.hour)) {
            case MISSING -> throw new HttpError(404, "Salle introuvable.");
            case CONFLICT -> throw new HttpError(409, "La salle ou votre créneau est déjà réservé.");
            case CREATED -> Http.json(exchange, 201, "Réservation confirmée.");
        }
    }

    private void cancel(HttpExchange exchange) throws IOException, SQLException {
        var user = Http.writer(exchange);
        if (!repository.cancel(user.id(), Http.pathNumber(exchange), BookingWindow.current())) {
            throw new HttpError(404, "Réservation introuvable ou déjà commencée.");
        }
        Http.json(exchange, 200, "Réservation annulée.");
    }
}

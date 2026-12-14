package ma.ensa.smartcampus.http;

import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Dispatch on the entire path before checking credentials or reading the request body. */
public final class Router implements HttpHandler {
    @FunctionalInterface
    public interface Action {
        void handle(HttpExchange exchange) throws IOException, SQLException;
    }

    private record Route(Pattern path, String method, Action action) {}
    private final List<Route> routes = new ArrayList<>();

    public void get(String path, Action action) {
        route(Pattern.quote(path), "GET", action);
    }

    public void post(String path, Action action) {
        route(Pattern.quote(path), "POST", action);
    }

    public void route(String pattern, String method, Action action) {
        routes.add(new Route(Pattern.compile(pattern), method, action));
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            exchange.getResponseHeaders().set("Cache-Control", "no-store");
            exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
            try {
                dispatch(exchange);
            } catch (HttpError e) {
                error(exchange, e.status(), e.getMessage());
            } catch (JsonParseException | DateTimeParseException | NumberFormatException e) {
                error(exchange, 400, "Données invalides.");
            } catch (SQLException e) {
                System.err.println("Database error, SQLState " + e.getSQLState());
                error(exchange, 503, "Service indisponible. Réessayez dans un instant.");
            } catch (RuntimeException e) {
                System.err.println("Unhandled request error: " + e.getClass().getName());
                error(exchange, 500, "Erreur interne du serveur.");
            }
        }
    }

    private void dispatch(HttpExchange exchange) throws IOException, SQLException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        List<String> allowed = new ArrayList<>();
        for (var route : routes) {
            if (!route.path.matcher(path).matches()) continue;
            allowed.add(route.method);
            // A HEAD request must never invalidate a session.
            boolean head = route.method.equals("GET") && !"/logout".equals(path);
            if (head) allowed.add("HEAD");
            if (route.method.equals(method) || (head && method.equals("HEAD"))) {
                route.action.handle(exchange);
                return;
            }
        }
        if (!allowed.isEmpty()) {
            exchange.getResponseHeaders().set("Allow", String.join(", ", allowed));
            throw new HttpError(405, "Méthode refusée.");
        }
        throw new HttpError(404, "Route inconnue.");
    }

    private static void error(HttpExchange exchange, int status, String message) throws IOException {
        if (exchange.getResponseCode() != -1) return;
        Http.json(exchange, status, Map.of("status", status, "message", message));
    }
}

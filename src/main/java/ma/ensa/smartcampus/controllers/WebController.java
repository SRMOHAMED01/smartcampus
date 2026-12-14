package ma.ensa.smartcampus.controllers;

import com.sun.net.httpserver.HttpExchange;
import ma.ensa.smartcampus.http.Http;
import ma.ensa.smartcampus.http.HttpError;
import ma.ensa.smartcampus.http.Router;

import java.io.IOException;

public final class WebController {
    public void registerRoutes(Router router) {
        router.route("/|/index[.]html|/(campus|connexion|emploi-du-temps|absences|notes|salles|reservations)/?",
                "GET", WebController::index);
        router.route("/favicon[.]svg|/assets/[a-zA-Z0-9_-]+[.](js|css|webp|woff2)", "GET", WebController::asset);
    }

    static boolean hasBundle() {
        return WebController.class.getResource("/web/index.html") != null;
    }

    static void index(HttpExchange exchange) throws IOException {
        if (!hasBundle()) {
            Http.redirect(exchange, "/login");
            return;
        }
        serve(exchange, "/index.html", "text/html; charset=utf-8");
    }

    private static void asset(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String type = switch (path.substring(path.lastIndexOf('.') + 1)) {
            case "css" -> "text/css; charset=utf-8";
            case "js" -> "text/javascript; charset=utf-8";
            case "svg" -> "image/svg+xml";
            case "webp" -> "image/webp";
            case "woff2" -> "font/woff2";
            default -> throw new HttpError(404, "Fichier introuvable.");
        };
        serve(exchange, path, type);
    }

    private static void serve(HttpExchange exchange, String path, String type) throws IOException {
        try (var file = WebController.class.getResourceAsStream("/web" + path)) {
            if (file == null) throw new HttpError(404, "Fichier introuvable.");
            if (path.startsWith("/assets/")) {
                exchange.getResponseHeaders().set("Cache-Control", "public, max-age=31536000, immutable");
            }
            exchange.getResponseHeaders().set("Content-Type", type);
            boolean head = "HEAD".equals(exchange.getRequestMethod());
            exchange.sendResponseHeaders(200, head ? -1 : 0);
            if (!head) file.transferTo(exchange.getResponseBody());
        }
    }
}

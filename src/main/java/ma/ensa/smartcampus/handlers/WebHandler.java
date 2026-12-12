package ma.ensa.smartcampus.handlers;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;

public class WebHandler implements HttpHandler {
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getPath();
            if (path.matches("/(campus|connexion|emploi-du-temps|absences|notes|salles|reservations)?/?"))
                path = "/index.html";
            if (!path.equals("/index.html") && !path.equals("/favicon.svg") && !path.matches("/assets/[a-zA-Z0-9_-]+[.](js|css)")) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }
            try (var file = getClass().getResourceAsStream("/web" + path)) {
                if (file == null) {
                    if (path.equals("/index.html")) {
                        exchange.getResponseHeaders().set("Location", "/login");
                        exchange.sendResponseHeaders(302, -1);
                    } else exchange.sendResponseHeaders(404, -1);
                    return;
                }
                var type = path.endsWith(".svg") ? "image/svg+xml" : path.endsWith(".css") ? "text/css" : path.endsWith(".js") ? "text/javascript" : "text/html";
                exchange.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
                exchange.sendResponseHeaders(200, 0);
                file.transferTo(exchange.getResponseBody());
            }
        }
    }
}

package ma.ensa.smartcampus.controllers;

import com.sun.net.httpserver.HttpExchange;
import ma.ensa.smartcampus.auth.AuthService;
import ma.ensa.smartcampus.http.Http;
import ma.ensa.smartcampus.http.HttpError;
import ma.ensa.smartcampus.http.Router;
import ma.ensa.smartcampus.util.CampusTime;
import ma.ensa.smartcampus.util.SessionManager;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

public final class AuthController {
    public void registerRoutes(Router router) {
        router.get("/login", this::form);
        router.post("/login", this::login);
        router.get("/logout", this::logout);
        router.get("/api/v1/session", this::profile);
    }

    private final AuthService auth = new AuthService();

    private void form(HttpExchange exchange) throws IOException {
        if (WebController.hasBundle()) WebController.index(exchange);
        else FallbackPages.login(exchange, false);
    }

    private void login(HttpExchange exchange) throws IOException, SQLException {
        String body = Http.body(exchange, 8192);
        var user = auth.authenticate(parameter(body, "email"), parameter(body, "password"));
        boolean api = Http.isCampusRequest(exchange);
        if (user == null) {
            if (api) throw new HttpError(401, "Adresse universitaire ou mot de passe incorrect.");
            FallbackPages.login(exchange, true);
            return;
        }

        SessionManager.invalidateSession(Http.sessionId(exchange));
        String session = SessionManager.createSession(user);
        exchange.getResponseHeaders().add("Set-Cookie", "SESSIONID=" + session + cookieOptions());
        if (api) exchange.sendResponseHeaders(204, -1);
        else Http.redirect(exchange, user.dashboardPath());
    }

    private void logout(HttpExchange exchange) throws IOException {
        SessionManager.invalidateSession(Http.sessionId(exchange));
        exchange.getResponseHeaders().add("Set-Cookie", "SESSIONID=; Max-Age=0" + cookieOptions());
        Http.redirect(exchange, "/");
    }

    private void profile(HttpExchange exchange) throws IOException {
        var user = Http.user(exchange);
        record Profile(int id, String name, String role, String program, String group, String now) {}
        Http.json(exchange, 200, new Profile(user.id(), user.getNomComplet(), user.role(),
                user.filiere(), user.groupe(), CampusTime.now().toString()));
    }

    private static String cookieOptions() {
        return "; Path=/; HttpOnly; SameSite=Lax" + (Boolean.parseBoolean(System.getenv("COOKIE_SECURE")) ? "; Secure" : "");
    }

    private static String parameter(String body, String name) {
        for (String pair : body.split("&")) {
            if (pair.startsWith(name + "=")) {
                try {
                    return URLDecoder.decode(pair.substring(name.length() + 1), StandardCharsets.UTF_8);
                } catch (IllegalArgumentException invalidEncoding) {
                    throw new HttpError(400, "Formulaire invalide.");
                }
            }
        }
        return null;
    }
}

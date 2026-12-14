package ma.ensa.smartcampus.controllers;

import com.sun.net.httpserver.HttpExchange;
import ma.ensa.smartcampus.http.Http;
import ma.ensa.smartcampus.model.User;
import ma.ensa.smartcampus.util.HtmlUtil;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Minimal HTML for standalone Java builds without the React bundle. */
final class FallbackPages {
    private FallbackPages() {}

    static void login(HttpExchange exchange, boolean error) throws IOException {
        Http.text(exchange, error ? 401 : 200, "text/html", """
                <!doctype html><html lang="fr"><meta charset="utf-8"><title>Connexion · ENSA Khouribga</title>
                <h1>ENSA Khouribga</h1>
                <form action="/login" method="post">
                <label>Adresse universitaire <input type="email" name="email" required></label>
                <label>Mot de passe <input type="password" name="password" required></label>
                <button>Se connecter</button>
                </form>%s</html>
                """.formatted(error ? "<p>Identifiants incorrects. Réessayez.</p>" : ""));
    }

    static void dashboard(HttpExchange exchange, User user, Map<String, List<Map<String, Object>>> data)
            throws IOException {
        var titles = Map.of("courses", "Cours", "exams", "Examens", "announcements", "Annonces",
                "meetings", "Réunions", "users", "Utilisateurs");
        var html = new StringBuilder("<!doctype html><html lang=fr><meta charset=utf-8><title>SmartCampus</title>");
        html.append("<h1>").append(HtmlUtil.esc(user.getNomComplet())).append("</h1><a href='/logout'>Déconnexion</a>");
        data.forEach((section, rows) -> {
            html.append("<h2>").append(titles.get(section)).append("</h2>");
            for (var row : rows) {
                html.append("<p>");
                row.forEach((key, value) -> {
                    if (value != null && !key.equals("id")) html.append(HtmlUtil.esc(value.toString())).append(" ");
                });
                html.append("</p>");
            }
        });
        Http.text(exchange, 200, "text/html", html.append("</html>").toString());
    }
}

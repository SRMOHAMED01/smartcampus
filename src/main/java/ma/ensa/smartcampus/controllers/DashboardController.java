package ma.ensa.smartcampus.controllers;

import com.sun.net.httpserver.HttpExchange;
import ma.ensa.smartcampus.academics.DashboardRepository;
import ma.ensa.smartcampus.http.Http;
import ma.ensa.smartcampus.http.Router;
import ma.ensa.smartcampus.util.DBUtil;
import ma.ensa.smartcampus.util.SessionManager;

import java.io.IOException;
import java.sql.SQLException;

public final class DashboardController {
    public void registerRoutes(Router router) {
        router.route("/dashboard/(etudiant|professeur|admin)", "GET", this::page);
        router.get("/api/v1/dashboard", this::summary);
    }

    private final DashboardRepository repository = new DashboardRepository();

    private void summary(HttpExchange exchange) throws IOException, SQLException {
        Http.json(exchange, 200, repository.load(Http.user(exchange)));
    }

    private void page(HttpExchange exchange) throws IOException, SQLException {
        var user = SessionManager.getUser(Http.sessionId(exchange));
        if (user == null || !user.dashboardPath().equals(exchange.getRequestURI().getPath())) {
            Http.redirect(exchange, "/login");
            return;
        }
        if (WebController.hasBundle()) {
            DBUtil.checkReady();
            WebController.index(exchange);
            return;
        }
        FallbackPages.dashboard(exchange, user, repository.load(user));
    }
}

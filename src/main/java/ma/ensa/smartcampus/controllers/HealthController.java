package ma.ensa.smartcampus.controllers;

import ma.ensa.smartcampus.http.Http;
import ma.ensa.smartcampus.http.Router;
import ma.ensa.smartcampus.util.DBUtil;

import java.util.Map;

public final class HealthController {
    public void registerRoutes(Router router) {
        router.get("/health", x -> Http.json(x, 200,
                Map.of("status", "UP", "service", "SmartCampus", "version", "2.0")));
        router.get("/ready", x -> {
            DBUtil.checkReady();
            x.sendResponseHeaders(200, -1);
        });
    }
}

package ma.ensa.smartcampus.controllers;

import com.sun.net.httpserver.HttpExchange;
import ma.ensa.smartcampus.academics.GradeRepository;
import ma.ensa.smartcampus.academics.GradeRepository.Grades;
import ma.ensa.smartcampus.http.Http;
import ma.ensa.smartcampus.http.HttpError;
import ma.ensa.smartcampus.http.Router;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;

public final class GradeController {
    public void registerRoutes(Router router) {
        router.get("/api/v1/grades", this::list);
        router.post("/api/v1/grades", this::save);
    }

    private final GradeRepository repository = new GradeRepository();

    private void list(HttpExchange exchange) throws IOException, SQLException {
        var user = Http.user(exchange);
        if (user.isAdmin()) throw new HttpError(403, "Accès refusé.");
        Http.json(exchange, 200, repository.read(user.id()));
    }

    private static boolean valid(BigDecimal value) {
        return value != null && value.signum() >= 0 && value.compareTo(BigDecimal.valueOf(20)) <= 0
                && value.scale() <= 2 && value.scale() >= -2;
    }

    private void save(HttpExchange exchange) throws IOException, SQLException {
        var teacher = Http.teacher(exchange);
        var grades = Http.readJson(exchange, Grades.class);
        if (!valid(grades.cc()) || !valid(grades.tp()) || !valid(grades.exam()) || !valid(grades.result())) {
            throw new HttpError(400, "Saisissez quatre notes de 0 à 20 avec deux décimales au maximum.");
        }
        if (grades.course() < 1 || grades.student() < 1 || !repository.save(teacher.id(), grades)) {
            throw new HttpError(400, "Vérifiez le cours et l’inscription de l’étudiant.");
        }
        Http.json(exchange, 200, "Notes enregistrées.");
    }
}

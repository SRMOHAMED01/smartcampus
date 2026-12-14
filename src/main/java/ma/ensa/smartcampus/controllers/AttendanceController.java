package ma.ensa.smartcampus.controllers;

import com.sun.net.httpserver.HttpExchange;
import ma.ensa.smartcampus.academics.AttendanceRepository;
import ma.ensa.smartcampus.academics.AttendanceRepository.Mark;
import ma.ensa.smartcampus.http.Http;
import ma.ensa.smartcampus.http.HttpError;
import ma.ensa.smartcampus.http.Router;
import ma.ensa.smartcampus.util.CampusTime;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Set;

public final class AttendanceController {
    public void registerRoutes(Router router) {
        router.route("/api/v1/week/-?[0-9]{1,2}", "GET", this::week);
        router.post("/api/v1/attendance", this::mark);
    }

    private final AttendanceRepository repository = new AttendanceRepository();

    private void week(HttpExchange exchange) throws IOException, SQLException {
        var user = Http.user(exchange);
        var day = CampusTime.today().plusWeeks(Http.pathNumber(exchange));
        Http.json(exchange, 200, repository.week(user.id(), day));
    }

    private void mark(HttpExchange exchange) throws IOException, SQLException {
        var teacher = Http.teacher(exchange);
        Mark mark = Http.readJson(exchange, Mark.class);
        if (mark.session() < 1 || mark.student() < 1 || mark.date() == null || mark.status() == null
                || !Set.of("Présent", "Absent", "Justifié").contains(mark.status())) {
            throw new HttpError(400, "Données d’appel invalides.");
        }
        var date = LocalDate.parse(mark.date());
        if (date.isAfter(CampusTime.today()) || date.getYear() < 1
                || !repository.save(teacher.id(), mark, date)) {
            throw new HttpError(400, "Vérifiez la séance, la date et l’inscription de l’étudiant.");
        }
        Http.json(exchange, 200, "Présence enregistrée.");
    }
}

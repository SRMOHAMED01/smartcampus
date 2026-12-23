package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.academics.AttendanceRepository;
import ma.ensa.smartcampus.academics.GradeRepository;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AcademicController {
    private final AttendanceRepository attendance;
    private final GradeRepository grades;
    private final Clock clock;

    @GetMapping("/week/{offset}")
    public List<Map<String, Object>> week(@AuthenticationPrincipal CampusPrincipal user, @PathVariable int offset) {
        if (offset < -52 || offset > 52) throw ApiException.invalid("Semaine hors limites.");
        return attendance.week(user.getId(), LocalDate.now(clock).plusWeeks(offset));
    }

    @PostMapping("/attendance")
    public Message mark(@AuthenticationPrincipal CampusPrincipal teacher, @RequestBody AttendanceRepository.Mark mark) {
        if (mark.date() == null || mark.date().getYear() < 1 || mark.date().isAfter(LocalDate.now(clock))
                || mark.status() == null || !Set.of("Présent", "Absent", "Justifié").contains(mark.status())
                || !attendance.save(teacher.getId(), mark)) {
            throw ApiException.invalid("Vérifiez la séance, la date et l’inscription de l’étudiant.");
        }
        return new Message("Présence enregistrée.");
    }

    @GetMapping("/grades")
    public List<GradeRepository.Entry> list(@AuthenticationPrincipal CampusPrincipal user) {
        return grades.read(user.getId());
    }

    @PostMapping("/grades")
    public Message save(@AuthenticationPrincipal CampusPrincipal teacher, @RequestBody GradeRepository.Grades entry) {
        if (!valid(entry.cc()) || !valid(entry.tp()) || !valid(entry.exam()) || !valid(entry.result())) {
            throw ApiException.invalid("Saisissez quatre notes de 0 à 20 avec deux décimales au maximum.");
        }
        if (!grades.save(teacher.getId(), entry)) throw ApiException.invalid("Vérifiez le cours et l’inscription.");
        return new Message("Notes enregistrées.");
    }

    private static boolean valid(BigDecimal value) {
        return value != null && value.signum() >= 0 && value.compareTo(BigDecimal.valueOf(20)) <= 0
                && value.scale() <= 2 && value.scale() >= -2;
    }
}

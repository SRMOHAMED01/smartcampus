package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.AcademicAbsenceResponse;
import ma.ensa.smartcampus.dto.AcademicGradeEntryResponse;
import ma.ensa.smartcampus.dto.AcademicGradeValuesResponse;
import ma.ensa.smartcampus.dto.AcademicWeekEntryResponse;
import ma.ensa.smartcampus.dto.AttendanceRequest;
import ma.ensa.smartcampus.dto.GradeRequest;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.dto.GradeCorrectionRequest;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.repositories.AcademicRepository;
import ma.ensa.smartcampus.repositories.AcademicRepository.AbsenceRow;
import ma.ensa.smartcampus.repositories.AcademicRepository.GradeRow;
import ma.ensa.smartcampus.repositories.AcademicRepository.WeekRow;
import ma.ensa.smartcampus.repositories.SettingRepository;
import ma.ensa.smartcampus.repositories.AttendanceRiskRepository;
import ma.ensa.smartcampus.model.AttendanceRiskFlag;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AcademicService;
import ma.ensa.smartcampus.services.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Time;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AcademicServiceImpl implements AcademicService {
    private static final Map<String, Integer> DAYS = Map.of(
            "LUNDI", 0, "MARDI", 1, "MERCREDI", 2,
            "JEUDI", 3, "VENDREDI", 4, "SAMEDI", 5);

    private final AcademicRepository academic;
    private final ma.ensa.smartcampus.repositories.TimetableRepository timetable;
    private final SettingRepository settings;
    private final NotificationService notifications;
    private final AttendanceRiskRepository riskFlags;
    private final Clock clock;

    @Override
    public List<AcademicGradeEntryResponse> grades(CampusPrincipal user) {
        List<GradeRow> source = switch (user.getRole()) {
            case PROFESSEUR -> academic.teacherGrades(user.getId());
            case ETUDIANT -> academic.studentGrades(user.getId());
            default -> List.of();
        };
        List<AcademicGradeEntryResponse> result = new ArrayList<>();
        List<BigDecimal> courseAverages = new ArrayList<>();
        for (GradeRow row : source) {
            BigDecimal courseAverage = courseAverage(row);
            if (courseAverage != null) courseAverages.add(courseAverage);
            result.add(new AcademicGradeEntryResponse(
                    new AcademicGradeValuesResponse(row.getCourse(), row.getStudent(), row.getCc(),
                            row.getTp(), row.getExam(), row.getResult()),
                    row.getTitle(),
                    (Objects.toString(row.getPrenom(), "") + " " + Objects.toString(row.getNom(), "")).trim(),
                    row.getGroupe(), row.getAbsent(), row.getJustified(), courseAverage, null));
        }
        if (!result.isEmpty()) {
            BigDecimal semesterAverage = courseAverages.isEmpty() ? null :
                    courseAverages.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                            .divide(BigDecimal.valueOf(courseAverages.size()), 2, java.math.RoundingMode.HALF_UP);
            for (AcademicGradeEntryResponse entry : result) entry.setSemesterAverage(semesterAverage);
        }
        return result;
    }

    @Override
    public List<AcademicAbsenceResponse> absences(CampusPrincipal user) {
        if (user.getRole() != ma.ensa.smartcampus.model.RoleEnum.ETUDIANT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Accès réservé aux étudiants.");
        }
        List<AcademicAbsenceResponse> result = new ArrayList<>();
        for (AbsenceRow row : academic.studentAbsences(user.getId())) {
            result.add(new AcademicAbsenceResponse(row.getSession(), row.getCourse(), row.getTitle(),
                    row.getHeldOn(), row.getStatus()));
        }
        return result;
    }

    @Override
    @Transactional
    public Message saveGrade(CampusPrincipal user, GradeRequest request) {
        if (request.course() == null || request.student() == null) throw ApiException.invalid("Identifiant invalide.");
        if (academic.gradeOwnershipCount(request.course(), user.getId(), request.student()) == 0) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cette note ne vous appartient pas.");
        }
        String sessionType = request.sessionType() == null ? "NORMALE" : request.sessionType().toUpperCase();
        if (!List.of("NORMALE", "RATTRAPAGE").contains(sessionType)) {
            throw ApiException.invalid("Type de session invalide.");
        }
        academic.saveGrade(request.student(), request.course(), grade(request.cc()), grade(request.tp()),
                grade(request.exam()), grade(request.result()), sessionType);
        return new Message("Notes enregistrées.");
    }

    @Override
    @Transactional
    public Message publishGrade(CampusPrincipal user, int course, int student) {
        if (academic.gradeOwnershipCount(course, user.getId(), student) == 0) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cette note ne vous appartient pas.");
        }
        academic.publishGrade(student, course);
        notifications.notify(student, null, "GRADE_PUBLISHED",
                "Notes publiées", "Des notes ont été publiées.", "/notes");
        return new Message("Notes publiées.");
    }

    @Override
    @Transactional
    public Message correctGrade(CampusPrincipal user, GradeCorrectionRequest request) {
        if (request.course() == null || request.student() == null ||
                request.reason() == null || request.reason().isBlank()) {
            throw ApiException.invalid("Cours, étudiant et motif sont requis.");
        }
        if (academic.gradeOwnershipCount(request.course(), user.getId(), request.student()) == 0) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cette note ne vous appartient pas.");
        }
        BigDecimal cc = grade(request.cc()), tp = grade(request.tp()), exam = grade(request.exam()),
                result = grade(request.result());
        academic.correctGrade(request.student(), request.course(), cc, tp, exam, result);
        academic.logGradeCorrection(request.student(), request.course(), user.getId(),
                request.reason().strip(), cc, tp, exam, result);
        return new Message("Correction enregistrée.");
    }

    @Override
    public List<AcademicWeekEntryResponse> week(CampusPrincipal user, int offset) {
        if (offset < -52 || offset > 52) throw ApiException.invalid("Semaine hors limites.");
        LocalDate monday = LocalDateTime.now(clock).toLocalDate()
                .minusDays((LocalDateTime.now(clock).getDayOfWeek().getValue() - 1) % 7)
                .plusDays((long) offset * 7);
        List<WeekRow> rows = switch (user.getRole()) {
            case PROFESSEUR -> academic.teacherWeek(user.getId(), monday, monday.plusDays(6));
            case ETUDIANT -> academic.studentWeek(user.getId(), user.getGroup(), monday, monday.plusDays(6));
            case ADMINISTRATEUR -> academic.adminWeek();
        };
        List<AcademicWeekEntryResponse> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now(clock);
        for (WeekRow row : rows) {
            Integer dayOffset = DAYS.get(row.getJour());
            if (dayOffset == null) continue;
            LocalDate date = monday.plusDays(dayOffset);
            LocalTime debut = time(row.getHeure_debut());
            LocalTime fin = time(row.getHeure_fin());
            String debutText = debut.format(DateTimeFormatter.ofPattern("HH:mm"));
            String finText = fin.format(DateTimeFormatter.ofPattern("HH:mm"));
            result.add(new AcademicWeekEntryResponse(row.getId(), row.getJour(), debutText, finText,
                    row.getSalle(), row.getType_seance(), row.getGroupe(), row.getIntitule(),
                    row.getFiliere(), row.getProf(), row.getStatus(), row.getStudent(),
                    row.getPrenom() == null ? null : (row.getPrenom() + " " + row.getNom()),
                    row.getClasse(), date.toString(), debutText, finText,
                    !LocalDateTime.of(date, debut).isAfter(now)));
        }
        return result;
    }

    @Override
    @Transactional
    public Message saveAttendance(CampusPrincipal user, AttendanceRequest request) {
        if (request.session() == null || request.student() == null) throw ApiException.invalid("Identifiant invalide.");
        if (!List.of("Présent", "Absent", "Justifié").contains(request.status())) {
            throw ApiException.invalid("Statut d'appel invalide.");
        }
        if (request.date() == null) throw ApiException.invalid("Date invalide.");
        if (settingText("attendance_same_day_only", "true").equalsIgnoreCase("true")
                && !request.date().equals(LocalDate.now(clock))) {
            throw ApiException.invalid("L'appel n'est autorisé que le jour de la séance.");
        }
        if (academic.attendanceOwnershipCount(request.session(), user.getId(), request.student()) == 0) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cette présence ne vous appartient pas.");
        }
        var lesson = timetable.findById(request.session()).orElseThrow(() -> ApiException.invalid("Séance inconnue."));
        if (request.date().getDayOfWeek().getValue() != DAYS.get(lesson.getJour()) + 1
                || request.date().atTime(lesson.getHeureDebut()).isAfter(LocalDateTime.now(clock))) {
            throw ApiException.invalid("La date doit correspondre à une séance commencée.");
        }
        academic.saveAttendance(request.session(), request.student(), request.date(), request.status());
        notifications.notify(request.student(), null, "ABSENCE_RECORDED",
                "Appel enregistré", "Votre statut d'appel a été enregistré.", "/absences");
        flagAtRisk(request.student(), request.session());
        return new Message("Présence enregistrée.");
    }

    private void flagAtRisk(int studentId, int sessionId) {
        Integer courseId = academic.courseIdBySession(sessionId);
        if (courseId == null || riskFlags.existsByStudentIdAndCourseId(studentId, courseId)) return;
        int threshold = settingInt("absence_threshold_default", 3);
        int courseThreshold = settingInt("absence_threshold_course_" + courseId, threshold);
        if (academic.unjustifiedAbsences(studentId, courseId) >= courseThreshold) {
            riskFlags.save(new AttendanceRiskFlag(studentId, courseId));
            notifications.notify(studentId, null, "ABSENCE_RISK",
                    "Risque d'exclusion aux examens", "Vous avez atteint le seuil d'absences.", "/absences");
        }
    }

    private LocalTime time(Object value) {
        if (value instanceof Time time) return time.toLocalTime();
        return LocalTime.parse(value.toString());
    }

    private BigDecimal grade(Object value) {
        try {
            BigDecimal number = new BigDecimal(Objects.toString(value));
            BigDecimal scale = setting("grade_scale", "20");
            if (number.signum() < 0 || number.compareTo(scale) > 0) {
                throw ApiException.invalid("Chaque note doit être comprise entre 0 et " + scale + ".");
            }
            if (number.scale() > 2) throw ApiException.invalid("Maximum deux décimales.");
            return number;
        } catch (ApiException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw ApiException.invalid("Note invalide.");
        }
    }

    private BigDecimal courseAverage(GradeRow row) {
        if (row.getResult() != null) return row.getResult();
        BigDecimal cc = row.getCc();
        BigDecimal tp = row.getTp();
        BigDecimal exam = row.getExam();
        if (cc == null && tp == null && exam == null) return null;
        BigDecimal ccWeight = setting("grade_weight_cc", "25");
        BigDecimal tpWeight = setting("grade_weight_tp", "25");
        BigDecimal examWeight = setting("grade_weight_exam", "50");
        BigDecimal totalWeight = (cc == null ? BigDecimal.ZERO : ccWeight)
                .add(tp == null ? BigDecimal.ZERO : tpWeight)
                .add(exam == null ? BigDecimal.ZERO : examWeight);
        if (totalWeight.signum() == 0) return null;
        BigDecimal weighted = (cc == null ? BigDecimal.ZERO : cc.multiply(ccWeight))
                .add(tp == null ? BigDecimal.ZERO : tp.multiply(tpWeight))
                .add(exam == null ? BigDecimal.ZERO : exam.multiply(examWeight));
        return weighted.divide(totalWeight, 2, java.math.RoundingMode.HALF_UP);
    }

    private BigDecimal setting(String key, String defaultValue) {
        String value = settings.findById(key).map(setting -> setting.getValue()).orElse(defaultValue);
        try {
            return new BigDecimal(value);
        } catch (RuntimeException ex) {
            return new BigDecimal(defaultValue);
        }
    }

    private String settingText(String key, String defaultValue) {
        return settings.findById(key).map(setting -> setting.getValue()).orElse(defaultValue);
    }

    private int settingInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(settingText(key, String.valueOf(defaultValue)));
        } catch (RuntimeException ex) {
            return defaultValue;
        }
    }
}

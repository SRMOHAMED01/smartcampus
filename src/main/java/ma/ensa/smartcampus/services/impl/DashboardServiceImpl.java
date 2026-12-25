package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.model.*;
import ma.ensa.smartcampus.repositories.*;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.DashboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ma.ensa.smartcampus.dto.Dashboard.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private final CourseRepository courses;
    private final ExamRepository exams;
    private final AnnouncementRepository announcements;
    private final UserRepository users;
    private final MeetingRepository meetings;

    @Override
    public Dashboard load(CampusPrincipal user) {
        boolean admin = user.getRole() == RoleEnum.ADMINISTRATEUR;
        boolean student = user.getRole() == RoleEnum.ETUDIANT;
        var subjects = courses.visible(admin, user.getRole() == RoleEnum.PROFESSEUR ? user.getId() : null,
                        student ? user.getId() : null).stream()
                .map(c -> new Subject(c.getId(), c.getCode(), c.getIntitule(), c.getFiliere(),
                        c.getSemestre(), name(c.getTeacher())))
                .toList();
        var courseIds = subjects.stream().map(Subject::id).toList();
        var assessments = exams.upcomingAndPast(courseIds, student, user.getGroup()).stream()
                .map(e -> new ExamInfo(e.getId(), e.getCourse().getIntitule(), e.getCourse().getCode(),
                        e.getTypeExamen(), e.getDateExamen(), TIME.format(e.getHeureDebut()),
                        TIME.format(e.getHeureFin()), e.getSalle(), e.getFiliere(), e.getGroupe()))
                .toList();
        var news = announcements.visible(admin, user.getRole().name(), PageRequest.of(0, 10)).stream()
                .map(a -> new News(a.getId(), a.getTitre(), a.getContenu(), a.getCible(),
                        a.getDateCreation().toLocalDate(), name(a.getAuthor())))
                .toList();
        var events = student ? null : meetings.visible(admin, user.getId()).stream()
                .map(m -> new MeetingInfo(m.getId(), m.getTitre(), m.getDescription(), m.getParticipants(),
                        m.getDateReunion(), TIME.format(m.getHeureDebut()), TIME.format(m.getHeureFin()),
                        m.getSalle(), name(m.getTeacher())))
                .toList();
        var accounts = admin ? users.findAll(Sort.by("role", "nom", "prenom")).stream()
                .map(u -> new Account(u.getId(), u.fullName(), u.getEmail(), u.getRole(), u.getFiliere(), u.getGroupe()))
                .toList() : null;
        return new Dashboard(news, subjects, assessments, events, accounts);
    }

    private String name(User user) {
        return user == null ? null : user.fullName();
    }
}

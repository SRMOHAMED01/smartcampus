package ma.ensa.smartcampus.dto;

import ma.ensa.smartcampus.model.Role;
import java.time.LocalDate;
import java.util.List;

public record Dashboard(List<News> announcements, List<Subject> courses, List<ExamInfo> exams,
                        List<MeetingInfo> meetings, List<Account> users) {
    public record News(int id, String titre, String contenu, String cible, LocalDate date, String auteur) {}
    public record Subject(int id, String code, String intitule, String filiere, String semestre, String prof) {}
    public record ExamInfo(int id, String intitule, String code, String type, LocalDate date, String debut,
                           String fin, String salle, String filiere, String groupe) {}
    public record MeetingInfo(int id, String titre, String description, String participants, LocalDate date,
                              String debut, String fin, String salle, String prof) {}
    public record Account(int id, String name, String email, Role role, String filiere, String groupe) {}
}

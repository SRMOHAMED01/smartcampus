package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.ensa.smartcampus.model.RoleEnum;
import java.time.LocalDate;
import java.util.List;

@Data @NoArgsConstructor @AllArgsConstructor
public class Dashboard {
    private List<News> announcements;
    private List<Subject> courses;
    private List<ExamInfo> exams;
    private List<MeetingInfo> meetings;
    private List<Account> users;

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class News { private int id; private String titre; private String contenu; private String cible; private LocalDate date; private String auteur; }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class Subject { private int id; private String code; private String intitule; private String filiere; private String semestre; private String prof;
        public int id() { return id; }
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ExamInfo { private int id; private String intitule; private String code; private String type; private LocalDate date; private String debut; private String fin; private String salle; private String filiere; private String groupe; }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class MeetingInfo { private int id; private String titre; private String description; private String participants; private LocalDate date; private String debut; private String fin; private String salle; private String prof; }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class Account { private int id; private String name; private String email; private RoleEnum role; private String filiere; private String groupe; }
}

package ma.ensa.smartcampus.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

public final class AdminDtos {
    private AdminDtos() {}

    @Data @NoArgsConstructor @AllArgsConstructor
    public static class UserRequest {
        private String email; private String password; private String role; private String nom;
        private String prenom; private String filiere; private String groupe;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class UserUpdateRequest {
        private String email; private String role; private String nom; private String prenom;
        private String filiere; private String groupe;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class CourseRequest {
        private String intitule; private String code; private String filiere;
        private String semestre; private Integer teacherId;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class RoomRequest {
        private String name; private String location; private Integer capacity;
        private String equipment; private boolean bookable;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class SettingRequest {
        private String key; private String value;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class TimetableRequest {
        private Integer courseId; private String day; private LocalTime start; private LocalTime end;
        private String room; private String type; private String group;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ExamRequest {
        private Integer courseId; private String program; private String group; private LocalDate date;
        private LocalTime start; private LocalTime end; private String room; private String type;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class AnnouncementRequest {
        private String title; private String content; private String target;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class MeetingRequest {
        private Integer teacherId; private String title; private String description;
        private String participants; private LocalDate date; private LocalTime start;
        private LocalTime end; private String room;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class AcademicYearRequest {
        private String name; private boolean active;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class SemesterRequest {
        private Integer academicYearId; private String name; private boolean active;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class ProgramRequest {
        private String name;
    }
    @Data @NoArgsConstructor @AllArgsConstructor
    public static class StudentGroupRequest {
        private String name; private Integer programId;
    }
}

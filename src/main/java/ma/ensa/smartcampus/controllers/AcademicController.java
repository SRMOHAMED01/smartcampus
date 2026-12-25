package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import ma.ensa.smartcampus.dto.AttendanceRequest;
import ma.ensa.smartcampus.dto.AcademicAbsenceResponse;
import ma.ensa.smartcampus.dto.AcademicGradeEntryResponse;
import ma.ensa.smartcampus.dto.AcademicWeekEntryResponse;
import ma.ensa.smartcampus.dto.GradeCorrectionRequest;
import ma.ensa.smartcampus.dto.GradeRequest;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AcademicService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AcademicController {
    private final AcademicService academics;

    @GetMapping("/week/{offset}")
    public List<AcademicWeekEntryResponse> week(@AuthenticationPrincipal CampusPrincipal user, @PathVariable int offset) {
        return academics.week(user, offset);
    }

    @PostMapping("/attendance")
    public Message mark(@AuthenticationPrincipal CampusPrincipal teacher,
                        @Valid @RequestBody AttendanceRequest request) {
        return academics.saveAttendance(teacher, request);
    }

    @GetMapping("/grades")
    public List<AcademicGradeEntryResponse> list(@AuthenticationPrincipal CampusPrincipal user) {
        return academics.grades(user);
    }

    @PostMapping("/grades")
    public Message save(@AuthenticationPrincipal CampusPrincipal teacher,
                        @Valid @RequestBody GradeRequest request) {
        return academics.saveGrade(teacher, request);
    }

    @PostMapping("/grades/publish/{course}/{student}")
    public Message publish(@AuthenticationPrincipal CampusPrincipal teacher,
                           @PathVariable int course, @PathVariable int student) {
        return academics.publishGrade(teacher, course, student);
    }

    @PostMapping("/grades/correct")
    public Message correct(@AuthenticationPrincipal CampusPrincipal teacher,
                           @Valid @RequestBody GradeCorrectionRequest request) {
        return academics.correctGrade(teacher, request);
    }

    @GetMapping("/absences")
    public List<AcademicAbsenceResponse> absences(@AuthenticationPrincipal CampusPrincipal user) {
        return academics.absences(user);
    }
}

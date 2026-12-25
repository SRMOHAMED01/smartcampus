package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.AdminDtos.*;
import ma.ensa.smartcampus.dto.*;
import ma.ensa.smartcampus.model.AuditLog;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.AdminService;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminService admins;

    @GetMapping("/users")
    public List<AdminUserResponse> users() {
        return admins.users();
    }

    @PostMapping("/users")
    public AdminUserResponse createUser(@AuthenticationPrincipal CampusPrincipal actor,
                                          @RequestBody UserRequest request) {
        return admins.createUser(actor, request);
    }

    @PutMapping("/users/{id}")
    public AdminUserResponse updateUser(@AuthenticationPrincipal CampusPrincipal actor,
                                          @PathVariable int id, @RequestBody UserUpdateRequest request) {
        return admins.updateUser(actor, id, request);
    }

    @PostMapping("/users/{id}/deactivate")
    public void deactivateUser(@AuthenticationPrincipal CampusPrincipal actor, @PathVariable int id) {
        admins.deactivateUser(actor, id);
    }

    @PostMapping("/users/{id}/reactivate")
    public void reactivateUser(@AuthenticationPrincipal CampusPrincipal actor, @PathVariable int id) {
        admins.reactivateUser(actor, id);
    }

    @PostMapping("/users/{id}/password/reset")
    public void resetPassword(@AuthenticationPrincipal CampusPrincipal actor, @PathVariable int id,
                              @RequestParam String password) {
        admins.resetPassword(actor, id, password);
    }

    @GetMapping("/courses")
    public List<AdminCourseResponse> courses() {
        return admins.courses();
    }

    @PostMapping("/courses")
    public AdminCourseResponse createCourse(@AuthenticationPrincipal CampusPrincipal actor,
                                            @RequestBody CourseRequest request) {
        return admins.createCourse(actor, request);
    }

    @PutMapping("/courses/{id}")
    public AdminCourseResponse updateCourse(@AuthenticationPrincipal CampusPrincipal actor,
                                            @PathVariable int id, @RequestBody CourseRequest request) {
        return admins.updateCourse(actor, id, request);
    }

    @GetMapping("/rooms")
    public List<AdminRoomResponse> rooms() {
        return admins.rooms();
    }

    @PostMapping("/rooms")
    public AdminRoomResponse createRoom(@AuthenticationPrincipal CampusPrincipal actor,
                                          @RequestBody RoomRequest request) {
        return admins.createRoom(actor, request);
    }

    @PutMapping("/rooms/{id}")
    public AdminRoomResponse updateRoom(@AuthenticationPrincipal CampusPrincipal actor,
                                          @PathVariable int id, @RequestBody RoomRequest request) {
        return admins.updateRoom(actor, id, request);
    }

    @GetMapping("/settings")
    public List<AdminSettingResponse> settings() {
        return admins.settings();
    }

    @PutMapping("/settings")
    public Message setSetting(@AuthenticationPrincipal CampusPrincipal actor,
                                          @RequestBody SettingRequest request) {
        return admins.setSetting(actor, request);
    }

    @GetMapping("/audit")
    public Page<AuditLog> audit(@RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "20") int size) {
        return admins.audit(page, size);
    }

    @PostMapping("/users/import")
    public AdminImportResult importUsers(@AuthenticationPrincipal CampusPrincipal actor,
                                           @RequestBody String csv) {
        return admins.importUsers(actor, csv);
    }

    @PostMapping("/timetable")
    public AdminCreatedResponse createTimetable(@AuthenticationPrincipal CampusPrincipal actor,
                                               @RequestBody TimetableRequest request) {
        return admins.createTimetable(actor, request);
    }

    @PostMapping("/exams")
    public AdminCreatedResponse createExam(@AuthenticationPrincipal CampusPrincipal actor,
                                          @RequestBody ExamRequest request) {
        return admins.createExam(actor, request);
    }

    @PostMapping("/announcements")
    public AdminCreatedResponse createAnnouncement(@AuthenticationPrincipal CampusPrincipal actor,
                                                   @RequestBody AnnouncementRequest request) {
        return admins.createAnnouncement(actor, request);
    }

    @PostMapping("/meetings")
    public AdminCreatedResponse createMeeting(@AuthenticationPrincipal CampusPrincipal actor,
                                             @RequestBody MeetingRequest request) {
        return admins.createMeeting(actor, request);
    }

    @PostMapping("/academic-years")
    public AdminCreatedResponse createAcademicYear(@AuthenticationPrincipal CampusPrincipal actor,
                                                   @RequestBody AcademicYearRequest request) {
        return admins.createAcademicYear(actor, request);
    }

    @PostMapping("/semesters")
    public AdminCreatedResponse createSemester(@AuthenticationPrincipal CampusPrincipal actor,
                                              @RequestBody SemesterRequest request) {
        return admins.createSemester(actor, request);
    }

    @PostMapping("/programs")
    public AdminCreatedResponse createProgram(@AuthenticationPrincipal CampusPrincipal actor,
                                             @RequestBody ProgramRequest request) {
        return admins.createProgram(actor, request);
    }

    @PostMapping("/student-groups")
    public AdminCreatedResponse createStudentGroup(@AuthenticationPrincipal CampusPrincipal actor,
                                                  @RequestBody StudentGroupRequest request) {
        return admins.createStudentGroup(actor, request);
    }
}
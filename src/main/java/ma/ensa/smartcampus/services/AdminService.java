package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.dto.AdminDtos.*;
import ma.ensa.smartcampus.dto.AdminCourseResponse;
import ma.ensa.smartcampus.dto.AdminCreatedResponse;
import ma.ensa.smartcampus.dto.AdminImportResult;
import ma.ensa.smartcampus.dto.AdminRoomResponse;
import ma.ensa.smartcampus.dto.AdminSettingResponse;
import ma.ensa.smartcampus.dto.AdminUserResponse;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.model.AuditLog;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.data.domain.Page;

import java.util.List;

public interface AdminService {
    List<AdminUserResponse> users();
    AdminUserResponse createUser(CampusPrincipal actor, UserRequest request);
    AdminUserResponse updateUser(CampusPrincipal actor, int id, UserUpdateRequest request);
    void deactivateUser(CampusPrincipal actor, int id);
    void reactivateUser(CampusPrincipal actor, int id);
    void resetPassword(CampusPrincipal actor, int id, String password);
    List<AdminCourseResponse> courses();
    AdminCourseResponse createCourse(CampusPrincipal actor, CourseRequest request);
    AdminCourseResponse updateCourse(CampusPrincipal actor, int id, CourseRequest request);
    List<AdminRoomResponse> rooms();
    AdminRoomResponse createRoom(CampusPrincipal actor, RoomRequest request);
    AdminRoomResponse updateRoom(CampusPrincipal actor, int id, RoomRequest request);
    Message setSetting(CampusPrincipal actor, SettingRequest request);
    List<AdminSettingResponse> settings();
    Page<AuditLog> audit(int page, int size);
    AdminImportResult importUsers(CampusPrincipal actor, String csv);
    AdminCreatedResponse createTimetable(CampusPrincipal actor, TimetableRequest request);
    AdminCreatedResponse createExam(CampusPrincipal actor, ExamRequest request);
    AdminCreatedResponse createAnnouncement(CampusPrincipal actor, AnnouncementRequest request);
    AdminCreatedResponse createMeeting(CampusPrincipal actor, MeetingRequest request);
    AdminCreatedResponse createAcademicYear(CampusPrincipal actor, AcademicYearRequest request);
    AdminCreatedResponse createSemester(CampusPrincipal actor, SemesterRequest request);
    AdminCreatedResponse createProgram(CampusPrincipal actor, ProgramRequest request);
    AdminCreatedResponse createStudentGroup(CampusPrincipal actor, StudentGroupRequest request);
}

package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.dto.AttendanceRequest;
import ma.ensa.smartcampus.dto.AcademicAbsenceResponse;
import ma.ensa.smartcampus.dto.AcademicGradeEntryResponse;
import ma.ensa.smartcampus.dto.AcademicWeekEntryResponse;
import ma.ensa.smartcampus.dto.GradeCorrectionRequest;
import ma.ensa.smartcampus.dto.GradeRequest;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.security.CampusPrincipal;

import java.util.List;

public interface AcademicService {
    List<AcademicGradeEntryResponse> grades(CampusPrincipal user);
    Message saveGrade(CampusPrincipal user, GradeRequest request);
    Message publishGrade(CampusPrincipal user, int course, int student);
    Message correctGrade(CampusPrincipal user, GradeCorrectionRequest request);
    List<AcademicWeekEntryResponse> week(CampusPrincipal user, int offset);
    Message saveAttendance(CampusPrincipal user, AttendanceRequest request);
    List<AcademicAbsenceResponse> absences(CampusPrincipal user);
}

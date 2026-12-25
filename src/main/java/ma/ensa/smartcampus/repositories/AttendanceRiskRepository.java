package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.AttendanceRiskFlag;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AttendanceRiskRepository extends JpaRepository<AttendanceRiskFlag, Long> {
    boolean existsByStudentIdAndCourseId(int studentId, int courseId);
}

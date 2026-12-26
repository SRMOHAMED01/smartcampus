package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.AbsenceJustification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AbsenceJustificationRepository extends JpaRepository<AbsenceJustification, Long> {
    List<AbsenceJustification> findByStudentIdOrderBySubmittedAtDesc(int studentId);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select j from AbsenceJustification j where j.id = :id")
    java.util.Optional<AbsenceJustification> findLocked(long id);

    @org.springframework.data.jpa.repository.Query("""
            select j from AbsenceJustification j where exists (
                select t.id from TimetableSession t where t.id = j.sessionId and t.course.teacher.id = :teacher)
            order by j.submittedAt desc
            """)
    List<AbsenceJustification> forTeacher(int teacher);
    boolean existsByStudentIdAndSessionIdAndHeldOn(int studentId, int sessionId, LocalDate heldOn);
}

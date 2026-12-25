package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.AbsenceJustification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AbsenceJustificationRepository extends JpaRepository<AbsenceJustification, Long> {
    List<AbsenceJustification> findByStudentIdOrderBySubmittedAtDesc(int studentId);
    boolean existsByStudentIdAndSessionIdAndHeldOn(int studentId, int sessionId, LocalDate heldOn);
}

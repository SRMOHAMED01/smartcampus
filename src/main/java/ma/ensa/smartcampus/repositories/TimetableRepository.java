package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.TimetableSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalTime;
import java.util.List;

public interface TimetableRepository extends JpaRepository<TimetableSession,Integer> {
    List<TimetableSession> findByJourAndSalle(String jour, String salle);
    List<TimetableSession> findByJourAndCourse_Teacher_Id(String jour, Integer teacherId);
    List<TimetableSession> findByJourAndGroupe(String jour, String groupe);
}

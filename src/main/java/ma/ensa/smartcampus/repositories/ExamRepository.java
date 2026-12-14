package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Exam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Integer> {
    @EntityGraph(attributePaths = "course")
    @Query("""
            select e from Exam e where e.course.id in :courses
            and (:student = false or e.groupe is null or e.groupe = :studentGroup)
            order by e.dateExamen, e.heureDebut
            """)
    List<Exam> upcomingAndPast(List<Integer> courses, boolean student, String studentGroup);
}

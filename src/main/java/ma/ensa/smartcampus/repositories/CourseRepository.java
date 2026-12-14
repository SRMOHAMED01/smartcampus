package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Integer> {
    @EntityGraph(attributePaths = "teacher")
    @Query("""
            select c from Course c left join c.teacher t
            where :admin = true or t.id = :teacher or exists
              (select e.id from Enrollment e where e.course = c and e.student.id = :student)
            order by c.intitule
            """)
    List<Course> visible(boolean admin, Integer teacher, Integer student);
}

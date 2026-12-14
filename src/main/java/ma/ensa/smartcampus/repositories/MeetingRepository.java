package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface MeetingRepository extends JpaRepository<Meeting, Integer> {
    @EntityGraph(attributePaths = "teacher")
    @Query("""
            select m from Meeting m where :admin = true or m.teacher.id = :viewer
            order by m.dateReunion, m.heureDebut
            """)
    List<Meeting> visible(boolean admin, int viewer);
}

package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Integer> {
    @EntityGraph(attributePaths = "author")
    @Query("""
            select a from Announcement a where :admin = true or a.cible in ('TOUS', :role)
            order by a.dateCreation desc, a.id desc
            """)
    List<Announcement> visible(boolean admin, String role, Pageable page);
}

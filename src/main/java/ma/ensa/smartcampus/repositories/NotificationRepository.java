package ma.ensa.smartcampus.repositories;

import ma.ensa.smartcampus.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Page<Notification> findByUser_IdOrderByCreatedAtDesc(Integer userId, Pageable pageable);
    long countByUser_IdAndReadFalse(Integer userId);
    Optional<Notification> findByIdAndUser_Id(Long id, Integer userId);
}

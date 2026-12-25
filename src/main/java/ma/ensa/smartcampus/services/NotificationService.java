package ma.ensa.smartcampus.services;

import ma.ensa.smartcampus.dto.NotificationResponse;
import ma.ensa.smartcampus.model.RoleEnum;
import org.springframework.data.domain.Page;

public interface NotificationService {
    void notify(Integer userId, RoleEnum role, String type, String title, String message, String link);
    Page<NotificationResponse> list(Integer userId, int page, int size);
    long unreadCount(Integer userId);
    void markRead(Integer userId, Long notificationId);
    void markAllRead(Integer userId);
}

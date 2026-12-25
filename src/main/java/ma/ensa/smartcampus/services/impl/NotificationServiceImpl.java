package ma.ensa.smartcampus.services.impl;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.mappers.DtoMapper;
import ma.ensa.smartcampus.dto.NotificationResponse;
import ma.ensa.smartcampus.exception.ApiException;
import ma.ensa.smartcampus.model.Notification;
import ma.ensa.smartcampus.model.RoleEnum;
import ma.ensa.smartcampus.repositories.NotificationRepository;
import ma.ensa.smartcampus.repositories.UserRepository;
import ma.ensa.smartcampus.services.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final DtoMapper dtoMapper;

    @Override
    @Transactional
    public void notify(Integer userId, RoleEnum role, String type, String title, String message, String link) {
        if (userId != null) {
            users.findById(userId).ifPresent(user ->
                    notifications.save(new Notification(user, type, title, message, link)));
            return;
        }
        if (role != null) {
            users.findByRole(role).forEach(user ->
                    notifications.save(new Notification(user, type, title, message, link)));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(Integer userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        return notifications.findByUser_IdOrderByCreatedAtDesc(userId, PageRequest.of(safePage, safeSize))
                .map(this::response);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(Integer userId) {
        return notifications.countByUser_IdAndReadFalse(userId);
    }

    @Override
    @Transactional
    public void markRead(Integer userId, Long notificationId) {
        Notification notification = notifications.findByIdAndUser_Id(notificationId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification introuvable."));
        notification.markRead();
        notifications.save(notification);
    }

    @Override
    @Transactional
    public void markAllRead(Integer userId) {
        notifications.findByUser_IdOrderByCreatedAtDesc(userId, PageRequest.of(0, Integer.MAX_VALUE))
                .forEach(notification -> notification.markRead());
    }

    private NotificationResponse response(Notification notification) {
        return dtoMapper.toNotificationResponse(notification);
    }
}

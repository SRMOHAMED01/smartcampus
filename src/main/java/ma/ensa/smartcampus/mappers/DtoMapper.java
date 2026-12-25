package ma.ensa.smartcampus.mappers;

import ma.ensa.smartcampus.dto.NotificationResponse;
import ma.ensa.smartcampus.dto.Profile;
import ma.ensa.smartcampus.model.Notification;
import ma.ensa.smartcampus.model.User;
import ma.ensa.smartcampus.security.CampusPrincipal;
import org.springframework.stereotype.Component;

@Component
public class DtoMapper {
    public NotificationResponse toNotificationResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getLink(),
                notification.isRead(),
                notification.getCreatedAt());
    }

    public Profile toProfile(User user, java.time.LocalDateTime now) {
        return new Profile(
                user.getId(),
                user.fullName(),
                user.getRole(),
                user.getFiliere(),
                user.getGroupe(),
                now);
    }

    public Profile toProfile(CampusPrincipal user, java.time.LocalDateTime now) {
        return new Profile(
                user.getId(),
                user.getName(),
                user.getRole(),
                user.getProgram(),
                user.getGroup(),
                now);
    }
}

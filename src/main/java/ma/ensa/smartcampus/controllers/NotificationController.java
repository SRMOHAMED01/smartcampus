package ma.ensa.smartcampus.controllers;

import lombok.RequiredArgsConstructor;
import ma.ensa.smartcampus.dto.NotificationCountResponse;
import ma.ensa.smartcampus.dto.Message;
import ma.ensa.smartcampus.dto.NotificationResponse;
import ma.ensa.smartcampus.security.CampusPrincipal;
import ma.ensa.smartcampus.services.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Page<NotificationResponse>> list(
            @AuthenticationPrincipal CampusPrincipal user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(notificationService.list(user.getId(), page, size));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationCountResponse> unreadCount(@AuthenticationPrincipal CampusPrincipal user) {
        return ResponseEntity.ok(new NotificationCountResponse(notificationService.unreadCount(user.getId())));
    }

    @PostMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Message> markRead(@AuthenticationPrincipal CampusPrincipal user,
                                                         @PathVariable Long id) {
        notificationService.markRead(user.getId(), id);
        return ResponseEntity.ok(new Message("Notification marquée comme lue."));
    }

    @PostMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Message> markAllRead(@AuthenticationPrincipal CampusPrincipal user) {
        notificationService.markAllRead(user.getId());
        return ResponseEntity.ok(new Message("Notifications marquées comme lues."));
    }
}

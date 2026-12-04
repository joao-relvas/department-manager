package io.github.joaorelvas.dms.notification;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import io.github.joaorelvas.dms.notification.dto.NotificationDto;
import io.github.joaorelvas.dms.notification.service.NotificationService;
import io.github.joaorelvas.dms.security.AccessGuard;
import io.github.joaorelvas.dms.security.CurrentUser;

@RestController
@RequestMapping("/notifications")
public class NotificationController {
    private final NotificationService notificationService;
    private final AccessGuard access;
    private final CurrentUser me;

    public NotificationController(NotificationService notificationService, AccessGuard access, CurrentUser me) {
        this.notificationService = notificationService;
        this.access = access;
        this.me = me;
    }

    @GetMapping("/user/{userId}")
    public List<NotificationDto> getUserNotifications(@PathVariable Long userId) {
        access.requireSelf(userId);
        return notificationService.getNotificationsForUser(userId);
    }

    @GetMapping("/user/{userId}/unread-count")
    public long getUnreadCount(@PathVariable Long userId) {
        access.requireSelf(userId);
        return notificationService.getUnreadCount(userId);
    }

    @PutMapping("/{notificationId}/read")
    public void markAsRead(@PathVariable Long notificationId) {
        notificationService.markAsRead(notificationId, me.id());
    }

    @PutMapping("/user/{userId}/read-all")
    public void markAllAsRead(@PathVariable Long userId) {
        access.requireSelf(userId);
        notificationService.markAllAsRead(userId);
    }
}

package com.echoarchive.community.api;

import com.echoarchive.community.domain.model.CommunityNotification;
import com.echoarchive.community.domain.model.NotificationPreferences;
import com.echoarchive.community.domain.service.CommunityNotificationService;
import com.echoarchive.shared.security.CurrentUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/community/notifications")
public class NotificationController {

    private final CommunityNotificationService notificationService;

    public NotificationController(CommunityNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<CommunityNotification>> listNotifications(
        @CurrentUser UUID userId,
        @RequestParam(defaultValue = "false") boolean unreadOnly,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(notificationService.listMyNotifications(userId, unreadOnly, page, size));
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> markRead(@PathVariable UUID id, @CurrentUser UUID userId) {
        notificationService.markRead(id, userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/read-all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> markAllRead(@CurrentUser UUID userId) {
        notificationService.markAllRead(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationPreferences> getPreferences(@CurrentUser UUID userId) {
        return ResponseEntity.ok(notificationService.getPreferences(userId));
    }

    @PatchMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<NotificationPreferences> updatePreferences(
        @CurrentUser UUID userId,
        @RequestBody NotificationPreferences prefs
    ) {
        return ResponseEntity.ok(notificationService.updatePreferences(userId, prefs));
    }
}

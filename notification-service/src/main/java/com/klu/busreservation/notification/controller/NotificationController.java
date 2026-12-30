package com.klu.busreservation.notification.controller;

import com.klu.busreservation.common.security.AuthenticatedUser;
import com.klu.busreservation.notification.dto.CreateNotificationRequest;
import com.klu.busreservation.notification.dto.NotificationResponse;
import com.klu.busreservation.notification.service.NotificationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class NotificationController {

    private final NotificationService notificationService;
    private final String internalKey;

    public NotificationController(NotificationService notificationService,
                                  @Value("${app.internal-key:dev-internal-key}") String internalKey) {
        this.notificationService = notificationService;
        this.internalKey = internalKey;
    }

    @GetMapping("/api/notifications/my")
    public List<NotificationResponse> myNotifications(@AuthenticationPrincipal AuthenticatedUser user) {
        return notificationService.myNotifications(user);
    }

    @PutMapping("/api/notifications/{id}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal AuthenticatedUser user,
                                         @PathVariable Long id) {
        return notificationService.markRead(user, id);
    }

    /**
     * Manual notification creation for testing/admin use. Not routed by the
     * gateway; guarded by the shared X-Internal-Key header.
     */
    @PostMapping("/internal/notifications")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationResponse createInternal(@Valid @RequestBody CreateNotificationRequest request,
                                               @RequestHeader(value = "X-Internal-Key", required = false) String key) {
        if (key == null || !key.equals(internalKey)) {
            throw new AccessDeniedException("Invalid internal key");
        }
        return notificationService.createInternal(request);
    }
}

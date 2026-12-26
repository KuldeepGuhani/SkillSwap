package com.skillswap.notification.controller;

import com.skillswap.notification.dto.NotificationResponse;
import com.skillswap.notification.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public List<NotificationResponse> inbox(@AuthenticationPrincipal Jwt jwt) {
        return notifications.inbox(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/unread-count")
    public long unread(@AuthenticationPrincipal Jwt jwt) {
        return notifications.unread(Long.parseLong(jwt.getSubject()));
    }

    @PutMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        notifications.markRead(Long.parseLong(jwt.getSubject()), id);
    }
}

package com.skillswap.notification.service;

import com.skillswap.notification.dto.NotificationResponse;
import com.skillswap.notification.entity.Notification;
import com.skillswap.notification.repository.NotificationRepository;
import com.skillswap.user.entity.User;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final EntityManager entities;

    public NotificationService(NotificationRepository notifications, EntityManager entities) {
        this.notifications = notifications;
        this.entities = entities;
    }

    @Transactional
    public void send(long actor, long recipient, Notification.Type type, long requestId) {
        notifications.save(new Notification(entities.getReference(User.class, recipient),
                entities.getReference(User.class, actor), type, requestId));
    }

    public List<NotificationResponse> inbox(long member) {
        return notifications.inbox(member);
    }

    public long unread(long member) {
        return notifications.countByRecipient_IdAndReadAtIsNull(member);
    }

    @Transactional
    public void markRead(long member, long id) {
        if (notifications.markRead(member, id, Instant.now()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}

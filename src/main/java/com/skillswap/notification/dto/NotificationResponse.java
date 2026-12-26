package com.skillswap.notification.dto;

import com.skillswap.notification.entity.Notification.Type;
import java.time.Instant;

public record NotificationResponse(long id, long requestId, String actorName, Type type,
                                   Instant createdAt, Instant readAt) {}

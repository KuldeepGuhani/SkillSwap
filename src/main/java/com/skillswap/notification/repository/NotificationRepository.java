package com.skillswap.notification.repository;

import com.skillswap.notification.dto.NotificationResponse;
import com.skillswap.notification.entity.Notification;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    @Query("""
            select new com.skillswap.notification.dto.NotificationResponse(
                n.id, n.requestId, n.actor.displayName, n.type, n.createdAt, n.readAt)
            from Notification n where n.recipient.id = :member order by n.id desc
            """)
    List<NotificationResponse> inbox(long member);

    long countByRecipient_IdAndReadAtIsNull(long member);

    @Modifying
    @Query("""
            update Notification n set n.readAt = coalesce(n.readAt, :now)
            where n.recipient.id = :member and n.id = :id
            """)
    int markRead(long member, long id, Instant now);
}

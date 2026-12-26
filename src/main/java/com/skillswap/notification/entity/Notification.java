package com.skillswap.notification.entity;

import com.skillswap.user.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications", indexes = @Index(columnList = "recipient_id, id DESC"))
public class Notification {
    public enum Type {
        REQUESTED, ACCEPTED, REJECTED, CANCELLED, STARTED, COMPLETED, REVIEWED, POST_LIKED, POST_COMMENTED
    }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id")
    private User actor;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;
    @Column(nullable = false)
    private long requestId;
    @Column(nullable = false)
    private Instant createdAt;
    private Instant readAt;

    protected Notification() {}

    public Notification(User recipient, User actor, Type type, long requestId) {
        this.recipient = recipient;
        this.actor = actor;
        this.type = type;
        this.requestId = requestId;
        this.createdAt = Instant.now();
    }
}

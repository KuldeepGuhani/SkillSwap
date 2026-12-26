package com.skillswap.swap.entity;

import com.skillswap.user.entity.User;
import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

import java.time.OffsetDateTime;

@Entity
@Table(name = "swap_requests")
@Check(constraints = "sender_id <> recipient_id")
public class SwapRequest {
    public enum Status { PENDING, ACCEPTED, REJECTED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id")
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    @ColumnDefault("'PENDING'")
    private Status status;

    @Column(name = "created_at", nullable = false, updatable = false)
    @ColumnDefault("CURRENT_TIMESTAMP")
    private OffsetDateTime createdAt;

    protected SwapRequest() {}

    public Long getId() { return id; }
    public long getSenderId() { return sender.getId(); }
    public long getRecipientId() { return recipient.getId(); }
    public Status getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }

    public void decide(Status decision) {
        if (status != Status.PENDING || decision == Status.PENDING) {
            throw new IllegalStateException("Invalid request transition");
        }
        status = decision;
    }
}

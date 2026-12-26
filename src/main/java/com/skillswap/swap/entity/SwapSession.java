package com.skillswap.swap.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SourceType;

import java.time.OffsetDateTime;

@Entity
@Table(name = "swap_sessions")
@Check(constraints = "completed_at >= started_at")
public class SwapSession {
    public enum Status { IN_PROGRESS, COMPLETED }

    @Id
    @Column(name = "request_id")
    private Long requestId;

    @MapsId
    @OneToOne(optional = false)
    @JoinColumn(name = "request_id")
    private SwapRequest request;

    @CreationTimestamp(source = SourceType.DB)
    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "started_at", nullable = false, updatable = false)
    private OffsetDateTime startedAt;

    @Column(name = "completed_at")
    private OffsetDateTime completedAt;

    protected SwapSession() {}

    public SwapSession(SwapRequest request) {
        this.request = request;
    }

    public Long getRequestId() { return requestId; }
    public long getSenderId() { return request.getSenderId(); }
    public long getRecipientId() { return request.getRecipientId(); }
    public OffsetDateTime getStartedAt() { return startedAt; }
    public OffsetDateTime getCompletedAt() { return completedAt; }
    public Status getStatus() { return completedAt == null ? Status.IN_PROGRESS : Status.COMPLETED; }
}

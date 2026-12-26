package com.skillswap.review.entity;

import com.skillswap.swap.entity.SwapSession;
import com.skillswap.user.entity.User;
import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

import java.time.OffsetDateTime;

@Entity
@Table(name = "reviews",
        uniqueConstraints = @UniqueConstraint(name = "reviews_request_id_reviewer_id_key",
                columnNames = {"request_id", "reviewer_id"}),
        indexes = @Index(name = "reviews_recipient_idx", columnList = "recipient_id, id DESC"))
@Check(constraints = "reviewer_id <> recipient_id AND rating BETWEEN 1 AND 5")
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id")
    private SwapSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_id")
    private User reviewer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;

    @Column(nullable = false)
    private int rating;

    @Column(length = 1000)
    private String feedback;

    @Column(name = "created_at", nullable = false, updatable = false)
    @ColumnDefault("CURRENT_TIMESTAMP")
    private OffsetDateTime createdAt;

    protected Review() {}

    public Long getId() { return id; }
    public User getReviewer() { return reviewer; }
    public long getRecipientId() { return recipient.getId(); }
    public int getRating() { return rating; }
    public String getFeedback() { return feedback; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}

package com.skillswap.auth.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="account_links")
public class AccountLink {
    public enum Purpose { RESET, VERIFY }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="user_id")
    private long userId;
    @Enumerated(EnumType.STRING)
    @Column(length=12)
    private Purpose purpose;
    private String digest;
    private Instant issuedAt;
    private Instant expiresAt;

    protected AccountLink() {}
    public AccountLink(long userId, Purpose purpose) {
        this.userId = userId;
        this.purpose = purpose;
    }

    public boolean canSend(Instant now) {
        return issuedAt == null || !issuedAt.plusSeconds(60).isAfter(now);
    }

    public void issue(String digest, Instant now) {
        this.digest = digest;
        issuedAt = now;
        expiresAt = now.plusSeconds(purpose == Purpose.RESET ? 1800 : 86400);
    }

    public boolean expired() { return !expiresAt.isAfter(Instant.now()); }
}

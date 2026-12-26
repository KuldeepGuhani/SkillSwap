package com.skillswap.auth.entity;

import com.skillswap.user.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String digest;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private User user;

    @Column(nullable = false)
    private Instant expiresAt;

    protected RefreshToken() {}

    public RefreshToken(User user, String digest, Instant expiresAt) {
        this.user = user;
        this.digest = digest;
        this.expiresAt = expiresAt;
    }

    public User user() { return user; }
    public Instant expiresAt() { return expiresAt; }
}

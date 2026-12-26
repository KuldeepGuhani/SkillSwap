package com.skillswap.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @NotBlank
    @Email
    @Size(max = 254)
    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @NotBlank
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name="email_verified", nullable=false)
    private boolean emailVerified;

    @Column(name="login_version", nullable=false)
    private long loginVersion;

    public boolean isEmailVerified() { return emailVerified; }
    public void verifyEmail() { emailVerified = true; }
    public long loginVersion() { return loginVersion; }
    public void resetPassword(String hash) {
        passwordHash = hash;
        loginVersion++;
    }

    @Column(length = 500)
    private String bio;

    @Column(length = 100)
    private String location;

    @Column(name = "profile_image_url", length = 2048)
    private String profileImageUrl;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    protected User() {
        // Required by JPA.
    }

    public User(String displayName, String email, String passwordHash) {
        this.displayName = displayName.strip();
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.passwordHash = passwordHash;
    }

    public Long getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public void updateProfile(String displayName, String bio, String location, String profileImageUrl) {
        this.displayName = displayName.strip();
        this.bio = bio;
        this.location = location;
        this.profileImageUrl = profileImageUrl;
    }

    public String getBio() {
        return bio;
    }

    public String getLocation() {
        return location;
    }

    public void setProfileImageUrl(String url) {
        this.profileImageUrl = url;
    }

    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

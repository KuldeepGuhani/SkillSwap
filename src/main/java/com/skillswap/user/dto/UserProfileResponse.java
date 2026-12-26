package com.skillswap.user.dto;

import com.skillswap.user.entity.User;
import java.time.Instant;

public record UserProfileResponse(Long id, String displayName, String email, String bio,
                                  String location, String profileImageUrl, Instant createdAt, Instant updatedAt,
                                  boolean emailVerified) {
    public UserProfileResponse(User user) {
        this(user.getId(), user.getDisplayName(), user.getEmail(), user.getBio(),
                user.getLocation(), user.getProfileImageUrl(), user.getCreatedAt(), user.getUpdatedAt(),
                user.isEmailVerified());
    }
}

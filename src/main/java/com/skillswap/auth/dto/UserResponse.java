package com.skillswap.auth.dto;

import com.skillswap.user.entity.User;

public record UserResponse(Long id, String displayName, String email) {
    public UserResponse(User user) {
        this(user.getId(), user.getDisplayName(), user.getEmail());
    }
}

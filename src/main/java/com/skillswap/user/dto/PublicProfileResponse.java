package com.skillswap.user.dto;

import com.skillswap.user.entity.User;

public record PublicProfileResponse(Long id, String displayName, String bio,
                                    String location, String profileImageUrl) {
    public PublicProfileResponse(User user) {
        this(user.getId(), user.getDisplayName(), user.getBio(), user.getLocation(), user.getProfileImageUrl());
    }
}

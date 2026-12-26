package com.skillswap.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record UpdateProfileRequest(
        @NotBlank @Size(max = 100) String displayName,
        @Size(max = 500) String bio,
        @Size(max = 100) String location,
        @Size(max = 2048) @URL(protocol = "https") String profileImageUrl
) {}

package com.skillswap.post.dto;

import com.skillswap.post.entity.PostType;
import jakarta.validation.constraints.*;

public record PostRequest(@NotNull PostType type,
                          @NotBlank @Size(max = 2000) @Pattern(regexp = "[^\\x00]*") String content,
                          @Positive Long skillId, String language) {}

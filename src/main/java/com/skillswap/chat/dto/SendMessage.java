package com.skillswap.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendMessage(@NotBlank @Size(max = 2000) String body) {}

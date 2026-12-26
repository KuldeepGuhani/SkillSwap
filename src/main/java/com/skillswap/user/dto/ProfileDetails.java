package com.skillswap.user.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.skillswap.review.dto.RatingSummary;

public record ProfileDetails(@JsonUnwrapped PublicProfileResponse profile,
                             @JsonUnwrapped RatingSummary ratings) {
}

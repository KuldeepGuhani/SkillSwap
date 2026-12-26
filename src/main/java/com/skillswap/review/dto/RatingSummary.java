package com.skillswap.review.dto;

import java.math.BigDecimal;

public record RatingSummary(BigDecimal averageRating, long reviewCount) {
}

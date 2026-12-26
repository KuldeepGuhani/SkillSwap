package com.skillswap.review.dto;

import java.time.OffsetDateTime;

public record ReviewResponse(long id, long reviewerId, String reviewerName, long recipientId,
                             int rating, String feedback, OffsetDateTime createdAt) {
}

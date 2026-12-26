package com.skillswap.review.controller;

import com.skillswap.review.dto.CreateReviewRequest;
import com.skillswap.review.dto.ReviewResponse;
import com.skillswap.review.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ReviewController {
    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    @PostMapping("/swap-sessions/{requestId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse create(@PathVariable long requestId, @AuthenticationPrincipal Jwt jwt,
                                 @Valid @RequestBody CreateReviewRequest input) {
        return reviews.create(requestId, Long.parseLong(jwt.getSubject()), input);
    }

    @GetMapping("/users/me/reviewed-sessions")
    public List<Long> reviewedSessions(@AuthenticationPrincipal Jwt jwt) {
        return reviews.reviewedSessions(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/users/{userId}/reviews")
    public List<ReviewResponse> received(@PathVariable long userId) {
        return reviews.received(userId);
    }
}

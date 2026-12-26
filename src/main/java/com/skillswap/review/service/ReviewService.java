package com.skillswap.review.service;

import com.skillswap.notification.entity.Notification.Type;
import com.skillswap.notification.service.NotificationService;

import com.skillswap.review.dto.CreateReviewRequest;
import com.skillswap.review.dto.RatingSummary;
import com.skillswap.review.dto.ReviewResponse;
import com.skillswap.review.repository.ReviewRepository;
import com.skillswap.swap.entity.SwapSession;
import com.skillswap.swap.repository.SwapSessionRepository;
import com.skillswap.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
public class ReviewService {
    private final ReviewRepository reviews;
    private final SwapSessionRepository sessions;
    private final UserService users;

    private final NotificationService notifications;

    public ReviewService(ReviewRepository reviews, SwapSessionRepository sessions, UserService users,
                         NotificationService notifications) {
        this.notifications = notifications;
        this.reviews = reviews;
        this.sessions = sessions;
        this.users = users;
    }

    @Transactional
    public ReviewResponse create(long requestId, long reviewer, CreateReviewRequest input) {
        var session = sessions.findById(requestId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Session not found"));
        if (reviewer != session.getSenderId() && reviewer != session.getRecipientId()) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        if (session.getStatus() != SwapSession.Status.COMPLETED) {
            throw new ResponseStatusException(CONFLICT, "Complete the session before reviewing");
        }
        long recipient = reviewer == session.getSenderId() ? session.getRecipientId() : session.getSenderId();
        String feedback = input.feedback() == null ? null : input.feedback().strip();
        var review = reviews.create(requestId, reviewer, recipient, input.rating(), feedback)
                .orElseThrow(() -> new ResponseStatusException(CONFLICT, "Session already reviewed"));
        notifications.send(reviewer, recipient, Type.REVIEWED, requestId);
        return new ReviewResponse(review.getId(), reviewer, review.getReviewer().getDisplayName(),
                review.getRecipientId(), review.getRating(), review.getFeedback(), review.getCreatedAt());
    }

    public List<Long> reviewedSessions(long member) {
        return reviews.reviewedSessions(member);
    }

    public List<ReviewResponse> received(long userId) {
        users.findUser(userId);
        return reviews.received(userId);
    }

    public RatingSummary summary(long userId) {
        return reviews.summary(userId);
    }
}

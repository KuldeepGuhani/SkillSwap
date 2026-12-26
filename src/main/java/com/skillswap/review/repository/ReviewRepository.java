package com.skillswap.review.repository;

import com.skillswap.review.dto.RatingSummary;
import com.skillswap.review.dto.ReviewResponse;
import com.skillswap.review.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    @Query("select r.session.requestId from Review r where r.reviewer.id = :member")
    List<Long> reviewedSessions(long member);

    @Query(value = """
            INSERT INTO reviews (request_id, reviewer_id, recipient_id, rating, feedback)
            VALUES (:requestId, :reviewer, :recipient, :rating, :feedback)
            ON CONFLICT (request_id, reviewer_id) DO NOTHING RETURNING *
            """, nativeQuery = true)
    Optional<Review> create(long requestId, long reviewer, long recipient, int rating, String feedback);

    @Query("""
            select new com.skillswap.review.dto.ReviewResponse(
                r.id, r.reviewer.id, r.reviewer.displayName, r.recipient.id,
                r.rating, r.feedback, r.createdAt)
            from Review r where r.recipient.id = :userId order by r.id desc
            """)
    List<ReviewResponse> received(long userId);

    @Query(value = """
            SELECT round(avg(rating), 2), count(*)
            FROM reviews WHERE recipient_id = :userId
            """, nativeQuery = true)
    RatingSummary summary(long userId);
}

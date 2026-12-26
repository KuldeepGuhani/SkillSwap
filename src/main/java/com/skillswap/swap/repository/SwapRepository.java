package com.skillswap.swap.repository;

import com.skillswap.swap.entity.SwapRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SwapRepository extends JpaRepository<SwapRequest, Long> {
    @Query("""
            select count(r) > 0 from SwapRequest r where r.status = ACCEPTED
            and ((r.sender.id = :me and r.recipient.id = :partner)
              or (r.recipient.id = :me and r.sender.id = :partner))
            """)
    boolean hasAcceptedSwap(long me, long partner);

    List<SwapRequest> findBySender_IdOrderByIdDesc(long senderId);

    List<SwapRequest> findByRecipient_IdOrderByIdDesc(long recipientId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SwapRequest r where r.id = :id")
    Optional<SwapRequest> lock(long id);

    // PostgreSQL returns no row if either member already sent a pending invitation.
    @Query(value = """
            INSERT INTO swap_requests (sender_id, recipient_id)
            VALUES (:sender, :recipient)
            ON CONFLICT DO NOTHING RETURNING *
            """, nativeQuery = true)
    Optional<SwapRequest> create(long sender, long recipient);
}

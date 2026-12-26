package com.skillswap.swap.repository;

import com.skillswap.swap.entity.SwapSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SwapSessionRepository extends JpaRepository<SwapSession, Long> {
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = """
            UPDATE swap_sessions SET completed_at = CURRENT_TIMESTAMP
            WHERE request_id = :id AND completed_at IS NULL
            """, nativeQuery = true)
    int complete(long id);

    @Query("""
            select s from SwapSession s join fetch s.request r
            where (r.sender.id = :member or r.recipient.id = :member)
              and s.completedAt is null
            order by s.startedAt desc, s.requestId desc
            """)
    List<SwapSession> active(long member);

    @Query("""
            select s from SwapSession s join fetch s.request r
            where (r.sender.id = :member or r.recipient.id = :member)
              and s.completedAt is not null
            order by s.completedAt desc, s.requestId desc
            """)
    List<SwapSession> history(long member);
}

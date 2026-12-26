package com.skillswap.chat.repository;

import com.skillswap.chat.dto.UnreadCount;
import com.skillswap.chat.entity.ChatMessage;
import org.springframework.data.jpa.repository.*;
import java.time.Instant;
import java.util.List;

public interface ChatRepository extends JpaRepository<ChatMessage, Long> {
    @Query("""
            select m from ChatMessage m
            where (m.sender.id = :me and m.recipient.id = :partner)
               or (m.sender.id = :partner and m.recipient.id = :me)
            order by m.id
            """)
    List<ChatMessage> history(long me, long partner);

    @Query("""
            select new com.skillswap.chat.dto.UnreadCount(m.sender.id, count(m))
            from ChatMessage m where m.recipient.id = :me and m.readAt is null
            group by m.sender.id
            """)
    List<UnreadCount> unread(long me);

    @Query(nativeQuery=true, value="SELECT EXISTS(SELECT 1 FROM hidden_members WHERE viewer=:me AND member=:partner)")
    boolean blocked(long me, long partner);

    @Modifying
    @Query("""
            update ChatMessage m set m.readAt = :now where m.sender.id = :partner
            and m.recipient.id = :me and m.readAt is null and m.id <= :through
            """)
    int markRead(long me, long partner, long through, Instant now);
}

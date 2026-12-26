package com.skillswap.chat.service;

import com.skillswap.chat.dto.UnreadCount;
import com.skillswap.chat.entity.ChatMessage;
import com.skillswap.chat.repository.ChatRepository;
import com.skillswap.swap.repository.SwapRepository;
import com.skillswap.user.service.UserService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@Service
public class ChatService {
    public record InboxChanged(long member) {}

    private final ChatRepository messages;
    private final SwapRepository swaps;
    private final UserService users;
    private final ApplicationEventPublisher events;

    public ChatService(ChatRepository messages, SwapRepository swaps, UserService users,
                       ApplicationEventPublisher events) {
        this.messages = messages;
        this.swaps = swaps;
        this.users = users;
        this.events = events;
    }

    private void requirePartner(long me, long partner) {
        if (me == partner || !swaps.hasAcceptedSwap(me, partner)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> history(long me, long partner) {
        requirePartner(me, partner);
        return messages.history(me, partner);
    }

    public List<UnreadCount> unread(long me) {
        return messages.unread(me);
    }

    @Transactional
    public ChatMessage send(long me, long partner, String body) {
        requirePartner(me, partner);
        if (messages.blocked(me, partner)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Messaging unavailable");
        var message = messages.save(new ChatMessage(users.findUser(me), users.findUser(partner), body.strip()));
        events.publishEvent(new InboxChanged(partner));
        events.publishEvent(new InboxChanged(me));
        return message;
    }

    @Transactional
    public void read(long me, long partner, long through) {
        requirePartner(me, partner);
        if (messages.markRead(me, partner, through, Instant.now()) > 0) {
            events.publishEvent(new InboxChanged(me));
        }
    }
}

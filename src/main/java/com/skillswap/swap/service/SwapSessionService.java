package com.skillswap.swap.service;

import com.skillswap.notification.entity.Notification.Type;
import com.skillswap.notification.service.NotificationService;

import com.skillswap.swap.entity.SwapRequest;
import com.skillswap.swap.entity.SwapSession;
import com.skillswap.swap.repository.SwapRepository;
import com.skillswap.swap.repository.SwapSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
public class SwapSessionService {
    private final SwapRepository requests;
    private final SwapSessionRepository sessions;

    private final NotificationService notifications;

    public SwapSessionService(SwapRepository requests, SwapSessionRepository sessions,
                              NotificationService notifications) {
        this.notifications = notifications;
        this.requests = requests;
        this.sessions = sessions;
    }

    private SwapRequest requireAcceptedSwap(long requestId, long actor) {
        var request = requests.lock(requestId).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        if (actor != request.getSenderId() && actor != request.getRecipientId()) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        if (request.getStatus() != SwapRequest.Status.ACCEPTED) {
            throw new ResponseStatusException(CONFLICT, "The swap must be accepted first");
        }
        return request;
    }

    @Transactional
    public SwapSession start(long requestId, long actor) {
        var request = requireAcceptedSwap(requestId, actor);
        if (sessions.existsById(requestId)) {
            throw new ResponseStatusException(CONFLICT, "This swap already has a session");
        }
        var session = sessions.saveAndFlush(new SwapSession(request));
        notifyPartner(session, actor, Type.STARTED);
        return session;
    }

    @Transactional
    public SwapSession complete(long requestId, long actor) {
        requireAcceptedSwap(requestId, actor);
        if (sessions.complete(requestId) == 0) {
            throw new ResponseStatusException(CONFLICT, "No active session for this swap");
        }
        var session = sessions.findById(requestId).orElseThrow();
        notifyPartner(session, actor, Type.COMPLETED);
        return session;
    }

    private void notifyPartner(SwapSession session, long actor, Type type) {
        long partner = actor == session.getSenderId() ? session.getRecipientId() : session.getSenderId();
        notifications.send(actor, partner, type, session.getRequestId());
    }

    public List<SwapSession> active(long actor) {
        return sessions.active(actor);
    }

    public List<SwapSession> history(long actor) {
        return sessions.history(actor);
    }
}

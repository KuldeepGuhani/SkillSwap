package com.skillswap.swap.service;

import com.skillswap.notification.entity.Notification.Type;
import com.skillswap.notification.service.NotificationService;

import com.skillswap.swap.entity.SwapRequest;
import com.skillswap.swap.repository.SwapRepository;
import com.skillswap.skill.repository.UserSkillRepository;
import com.skillswap.user.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static com.skillswap.swap.entity.SwapRequest.Status.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class SwapService {
    private final SwapRepository swaps;
    private final UserSkillRepository skills;
    private final UserService users;

    private final NotificationService notifications;

    public SwapService(SwapRepository swaps, UserSkillRepository skills, UserService users,
                       NotificationService notifications) {
        this.notifications = notifications;
        this.swaps = swaps;
        this.skills = skills;
        this.users = users;
    }

    public List<SwapRequest> sent(long userId) {
        return swaps.findBySender_IdOrderByIdDesc(userId);
    }

    public List<SwapRequest> received(long userId) {
        return swaps.findByRecipient_IdOrderByIdDesc(userId);
    }

    private void requireMatch(long sender, long recipient) {
        if (skills.findMatches(sender).stream().noneMatch(user -> user.getId() == recipient)) {
            throw new ResponseStatusException(CONFLICT, "Members must have reciprocal skills");
        }
    }

    @Transactional
    public SwapRequest send(long sender, long recipient) {
        if (sender == recipient) {
            throw new ResponseStatusException(BAD_REQUEST, "Cannot request a swap with yourself");
        }
        users.findUser(sender);
        users.findUser(recipient);
        requireMatch(sender, recipient);
        var request = swaps.create(sender, recipient).orElseThrow(() ->
                new ResponseStatusException(CONFLICT, "A request is already pending"));
        notifications.send(sender, recipient, Type.REQUESTED, request.getId());
        return request;
    }

    @Transactional
    public SwapRequest respond(long id, long actor, SwapRequest.Status decision) {
        var request = swaps.lock(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND));
        long allowed = decision == CANCELLED ? request.getSenderId() : request.getRecipientId();
        if (actor != allowed) {
            throw new ResponseStatusException(FORBIDDEN);
        }
        if (request.getStatus() != PENDING || decision == PENDING) {
            throw new ResponseStatusException(CONFLICT, "Invalid request transition");
        }
        if (decision == ACCEPTED) {
            requireMatch(request.getSenderId(), request.getRecipientId());
        }
        request.decide(decision);
        long partner = decision == CANCELLED ? request.getRecipientId() : request.getSenderId();
        notifications.send(actor, partner, Type.valueOf(decision.name()), id);
        return request;
    }
}

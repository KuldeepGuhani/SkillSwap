package com.skillswap.swap.controller;

import com.skillswap.swap.entity.SwapSession;
import com.skillswap.swap.service.SwapSessionService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/swap-sessions")
public class SwapSessionController {
    private final SwapSessionService sessions;

    public SwapSessionController(SwapSessionService sessions) {
        this.sessions = sessions;
    }

    @PostMapping("/{requestId}/start")
    @ResponseStatus(HttpStatus.CREATED)
    public SwapSession start(@PathVariable long requestId, @AuthenticationPrincipal Jwt jwt) {
        return sessions.start(requestId, Long.parseLong(jwt.getSubject()));
    }

    @PutMapping("/{requestId}/complete")
    public SwapSession complete(@PathVariable long requestId, @AuthenticationPrincipal Jwt jwt) {
        return sessions.complete(requestId, Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/active")
    public List<SwapSession> active(@AuthenticationPrincipal Jwt jwt) {
        return sessions.active(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/history")
    public List<SwapSession> history(@AuthenticationPrincipal Jwt jwt) {
        return sessions.history(Long.parseLong(jwt.getSubject()));
    }
}

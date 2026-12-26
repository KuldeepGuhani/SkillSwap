package com.skillswap.swap.controller;

import com.skillswap.swap.entity.SwapRequest;
import com.skillswap.swap.service.SwapService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.skillswap.swap.entity.SwapRequest.Status.*;

@RestController
@RequestMapping("/api/swap-requests")
public class SwapController {
    private final SwapService service;

    public SwapController(SwapService service) {
        this.service = service;
    }

    @PostMapping("/to/{recipientId}")
    @ResponseStatus(HttpStatus.CREATED)
    public SwapRequest send(@AuthenticationPrincipal Jwt jwt, @PathVariable long recipientId) {
        return service.send(Long.parseLong(jwt.getSubject()), recipientId);
    }

    @GetMapping("/sent")
    public List<SwapRequest> sent(@AuthenticationPrincipal Jwt jwt) {
        return service.sent(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/received")
    public List<SwapRequest> received(@AuthenticationPrincipal Jwt jwt) {
        return service.received(Long.parseLong(jwt.getSubject()));
    }

    @PutMapping("/{id}/accept")
    public SwapRequest accept(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return service.respond(id, Long.parseLong(jwt.getSubject()), ACCEPTED);
    }

    @PutMapping("/{id}/reject")
    public SwapRequest reject(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return service.respond(id, Long.parseLong(jwt.getSubject()), REJECTED);
    }

    @PutMapping("/{id}/cancel")
    public SwapRequest cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return service.respond(id, Long.parseLong(jwt.getSubject()), CANCELLED);
    }
}

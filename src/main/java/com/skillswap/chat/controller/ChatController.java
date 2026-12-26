package com.skillswap.chat.controller;

import com.skillswap.chat.dto.SendMessage;
import com.skillswap.chat.dto.UnreadCount;
import com.skillswap.chat.entity.ChatMessage;
import com.skillswap.chat.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private final ChatService chat;

    public ChatController(ChatService chat) { this.chat = chat; }

    @GetMapping("/unread")
    public List<UnreadCount> unread(@AuthenticationPrincipal Jwt jwt) {
        return chat.unread(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/{partner}")
    public List<ChatMessage> history(@AuthenticationPrincipal Jwt jwt, @PathVariable long partner) {
        return chat.history(Long.parseLong(jwt.getSubject()), partner);
    }

    @PostMapping("/{partner}")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatMessage send(@AuthenticationPrincipal Jwt jwt, @PathVariable long partner,
                            @Valid @RequestBody SendMessage input) {
        return chat.send(Long.parseLong(jwt.getSubject()), partner, input.body());
    }

    @PutMapping("/{partner}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@AuthenticationPrincipal Jwt jwt, @PathVariable long partner, @RequestParam long through) {
        chat.read(Long.parseLong(jwt.getSubject()), partner, through);
    }
}

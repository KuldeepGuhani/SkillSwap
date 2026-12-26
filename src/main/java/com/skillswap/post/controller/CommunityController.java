package com.skillswap.post.controller;

import com.skillswap.post.service.CommunityService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class CommunityController {
    private final CommunityService service;

    public CommunityController(CommunityService service) { this.service = service; }
    private long me(Jwt jwt) { return Long.parseLong(jwt.getSubject()); }

    public record Comment(@NotBlank @Size(max=1000) @Pattern(regexp="[^\\x00]*") String body) {}
    public record Report(@NotBlank @Size(max=300) @Pattern(regexp="[^\\x00]*") String reason) {}
    public record Preferences(@NotNull @Size(max=13) Set<@NotBlank String> languages) {}

    @PutMapping("/posts/{id}/like")
    public void like(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.like(me(jwt),id,true);
    }
    @DeleteMapping("/posts/{id}/like")
    public void unlike(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.like(me(jwt),id,false);
    }
    @GetMapping("/posts/{id}/comments")
    public List<Map<String,Object>> comments(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
            @RequestParam(defaultValue="9223372036854775807") @Positive long before) {
        return service.comments(me(jwt),id,before);
    }
    @PostMapping("/posts/{id}/comments")
    public void comment(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody Comment input) {
        service.comment(me(jwt),id,input.body());
    }
    @DeleteMapping("/comments/{id}")
    public void remove(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.removeComment(me(jwt),id);
    }
    @PostMapping("/posts/{id}/reports")
    public void report(@AuthenticationPrincipal Jwt jwt, @PathVariable long id, @Valid @RequestBody Report input) {
        service.report(me(jwt),id,input.reason());
    }
    @GetMapping("/users/me/community")
    public Map<String,Object> settings(@AuthenticationPrincipal Jwt jwt) {
        return service.settings(me(jwt));
    }
    @PutMapping("/users/me/languages")
    public void languages(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Preferences input) {
        service.preferences(me(jwt),input.languages());
    }
    @PutMapping("/users/{id}/block")
    public void block(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.block(me(jwt),id,true);
    }
    @DeleteMapping("/users/{id}/block")
    public void unblock(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        service.block(me(jwt),id,false);
    }
}

package com.skillswap.post.controller;

import com.skillswap.post.dto.*;
import com.skillswap.post.service.PostService;
import com.skillswap.post.service.CommunityService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class PostController {
    private final PostService posts;

    private final CommunityService community;

    public PostController(PostService posts, CommunityService community) {
        this.community = community;
        this.posts = posts;
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PostRequest input) {
        return posts.create(Long.parseLong(jwt.getSubject()), input);
    }

    @GetMapping({"/posts/feed", "/users/{authorId}/posts"})
    public CommunityService.Feed feed(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue="") String language, @PathVariable(required = false) Long authorId,
                                 @RequestParam(defaultValue = "0") @Min(0) @Max(1000000) int page,
                                 @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size) {
        return community.feed(Long.parseLong(jwt.getSubject()), authorId, language, page, size);
    }

    @GetMapping("/posts/{id}")
    public java.util.Map<String,Object> get(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return community.get(Long.parseLong(jwt.getSubject()), id);
    }

    @PutMapping("/posts/{id}")
    public PostResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                               @Valid @RequestBody PostRequest input) {
        return posts.update(Long.parseLong(jwt.getSubject()), id, input);
    }

    @DeleteMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        posts.delete(Long.parseLong(jwt.getSubject()), id);
    }
}

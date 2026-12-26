package com.skillswap.user.controller;

import com.skillswap.review.service.ReviewService;
import com.skillswap.user.dto.ProfileDetails;
import com.skillswap.user.dto.PublicProfileResponse;
import com.skillswap.user.dto.UpdateProfileRequest;
import com.skillswap.user.dto.UserProfileResponse;
import com.skillswap.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService users;
    private final ReviewService reviews;

    public UserController(UserService users, ReviewService reviews) {
        this.users = users;
        this.reviews = reviews;
    }

    @GetMapping("/me")
    public UserProfileResponse myProfile(@AuthenticationPrincipal Jwt jwt) {
        long myId = Long.parseLong(jwt.getSubject());
        return new UserProfileResponse(users.findUser(myId));
    }

    @PutMapping("/me")
    public UserProfileResponse updateProfile(@AuthenticationPrincipal Jwt jwt,
                                             @Valid @RequestBody UpdateProfileRequest request) {
        // Only the verified token decides whose profile changes.
        long myId = Long.parseLong(jwt.getSubject());
        return new UserProfileResponse(users.updateProfile(myId, request));
    }

    @GetMapping("/{id}")
    public ProfileDetails publicProfile(@PathVariable long id) {
        return new ProfileDetails(new PublicProfileResponse(users.findUser(id)), reviews.summary(id));
    }
}

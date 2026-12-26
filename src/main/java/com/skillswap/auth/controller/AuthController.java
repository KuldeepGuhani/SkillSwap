package com.skillswap.auth.controller;

import com.skillswap.auth.dto.AuthResponse;
import com.skillswap.auth.dto.LoginRequest;
import com.skillswap.auth.dto.RefreshTokenRequest;
import com.skillswap.auth.dto.RegisterRequest;
import com.skillswap.auth.dto.UserResponse;
import com.skillswap.auth.service.AuthService;
import com.skillswap.auth.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;

    private final java.util.Optional<AccountService> accounts;

    AuthController(AuthService auth, java.util.Optional<AccountService> accounts) {
        this.auth = auth;
        this.accounts = accounts;
    }

    @GetMapping("/account-links")
    public boolean accountLinksEnabled() {
        return accounts.isPresent();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse register(@Valid @RequestBody RegisterRequest input) {
        var user = auth.register(input.displayName(), input.email(), input.password());
        accounts.ifPresent(service -> service.requestVerification(user.getId()));
        return new UserResponse(user);
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest input) {
        return auth.login(input.email(), input.password());
    }

    @PostMapping("/refresh")
    AuthResponse refresh(@Valid @RequestBody RefreshTokenRequest input) {
        return auth.refresh(input.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody RefreshTokenRequest input) {
        auth.logout(input.refreshToken());
    }

    @GetMapping("/me")
    UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return new UserResponse(auth.currentUser(Long.parseLong(jwt.getSubject())));
    }
}

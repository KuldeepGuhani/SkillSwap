package com.skillswap.auth.controller;

import com.skillswap.auth.service.AccountService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="skillswap.account-links", havingValue="true")
@RestController
@RequestMapping("/api/auth")
public class AccountController {
    public record EmailRequest(@NotBlank @Email @Size(max=254) String email) {}
    public record Verify(@NotBlank @Size(max=128) String token) {}
    public record Reset(@NotBlank @Size(max=128) String token, @NotBlank @Size(min=12,max=72) String password) {}

    private final AccountService accounts;
    public AccountController(AccountService accounts) { this.accounts = accounts; }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgot(@Valid @RequestBody EmailRequest input) {
        accounts.requestReset(input.email());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody Reset input) {
        accounts.reset(input.token(),input.password());
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@Valid @RequestBody Verify input) {
        accounts.verify(input.token());
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void resend(@AuthenticationPrincipal Jwt jwt) {
        accounts.requestVerification(Long.parseLong(jwt.getSubject()));
    }
}

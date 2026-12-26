package com.skillswap.auth.controller;

import com.skillswap.auth.dto.AuthResponse;
import com.skillswap.auth.dto.LoginRequest;
import com.skillswap.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(value = "/api/auth/browser", headers = "X-SkillSwap=browser")
public class BrowserAuthController {
    private static final String COOKIE = "skillswap_refresh";
    private final AuthService auth;

    public BrowserAuthController(AuthService auth) {
        this.auth = auth;
    }

    public record Access(String accessToken) {}

    private Access issue(AuthResponse tokens, HttpServletRequest request, HttpServletResponse response) {
        var cookie = ResponseCookie.from(COOKIE, tokens == null ? "" : tokens.refreshToken())
                .httpOnly(true).sameSite("Strict").secure(request.isSecure())
                .path("/api/auth/browser");
        if (tokens == null) cookie.maxAge(0);
        response.addHeader("Set-Cookie", cookie.build().toString());
        return tokens == null ? null : new Access(tokens.accessToken());
    }

    @PostMapping("/login")
    public Access login(@Valid @RequestBody LoginRequest input, HttpServletRequest request,
                        HttpServletResponse response) {
        return issue(auth.login(input.email(), input.password()), request, response);
    }

    @PostMapping("/refresh")
    public Access refresh(@CookieValue(name = COOKIE, required = false) String value,
                          HttpServletRequest request, HttpServletResponse response) {
        if (value == null) {
            response.setStatus(204);
            return null;
        }
        return issue(auth.refresh(value), request, response);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@CookieValue(name = COOKIE, required = false) String value,
                       HttpServletRequest request, HttpServletResponse response) {
        if (value != null) auth.logout(value);
        issue(null, request, response);
    }
}

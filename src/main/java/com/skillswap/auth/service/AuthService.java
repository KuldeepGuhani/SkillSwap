package com.skillswap.auth.service;

import com.skillswap.auth.config.JwtConfig;
import com.skillswap.auth.dto.AuthResponse;
import com.skillswap.auth.entity.RefreshToken;
import com.skillswap.auth.repository.RefreshTokenRepository;

import com.skillswap.user.entity.User;
import com.skillswap.user.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class AuthService {
    private final UserRepository users;
    private final RefreshTokenRepository sessions;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final SecureRandom random = new SecureRandom();
    private final String dummyHash;

    AuthService(UserRepository users, RefreshTokenRepository sessions, PasswordEncoder passwords, JwtEncoder encoder) {
        this.users = users;
        this.sessions = sessions;
        this.passwords = passwords;
        this.encoder = encoder;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    public User register(String name, String email, String password) {
        checkLength(password);
        var user = new User(name, email, passwords.encode(password));
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            if (users.findByEmail(user.getEmail()).isPresent()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
            }
            throw ex;
        }
    }

    static void checkLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds 72 bytes");
        }
    }

    @Transactional
    public AuthResponse login(String email, String password) {
        checkLength(password);
        var user = users.findByEmail(email.strip().toLowerCase(Locale.ROOT));
        // Perform the same BCrypt work even for unknown accounts.
        if (!passwords.matches(password, user.map(User::passwordHash).orElse(dummyHash)) || user.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return issue(user.get(), Instant.now().plus(Duration.ofDays(7)));
    }

    @Transactional
    public AuthResponse refresh(String raw) {
        sessions.owner(digest(raw)).flatMap(users::lockAccount)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        var previous = sessions.findByDigest(digest(raw))
                .filter(token -> token.expiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        sessions.delete(previous);
        return issue(previous.user(), previous.expiresAt());
    }

    @Transactional
    public void logout(String raw) {
        sessions.findByDigest(digest(raw)).ifPresent(sessions::delete);
    }

    public User currentUser(long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private AuthResponse issue(User user, Instant sessionEnd) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER).audience(List.of(JwtConfig.AUDIENCE))
                .subject(user.getId().toString()).claim("roles", List.of("USER"))
                .claim("login_version", user.loginVersion())
                .id(UUID.randomUUID().toString()).issuedAt(now).expiresAt(now.plusSeconds(900)).build();
        String access = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.save(new RefreshToken(user, digest(refresh), sessionEnd));
        return new AuthResponse(access, refresh, 900);
    }

    static String digest(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}

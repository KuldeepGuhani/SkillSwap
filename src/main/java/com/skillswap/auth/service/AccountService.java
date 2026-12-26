package com.skillswap.auth.service;

import com.skillswap.auth.entity.AccountLink;
import com.skillswap.auth.entity.AccountLink.Purpose;
import com.skillswap.auth.repository.AccountLinkRepository;
import com.skillswap.auth.repository.RefreshTokenRepository;
import com.skillswap.user.entity.User;
import com.skillswap.user.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="skillswap.account-links", havingValue="true")
@Service
public class AccountService {
    private final AccountLinkRepository links;
    private final UserRepository users;
    private final RefreshTokenRepository sessions;
    private final PasswordEncoder passwords;
    private final ApplicationEventPublisher events;
    private final SecureRandom random = new SecureRandom();

    public AccountService(AccountLinkRepository links, UserRepository users, RefreshTokenRepository sessions,
                          PasswordEncoder passwords, ApplicationEventPublisher events) {
        this.links=links;
        this.users=users;
        this.sessions=sessions;
        this.passwords=passwords;
        this.events=events;
    }

    @Transactional
    public void requestReset(String email) {
        users.findByEmail(email.strip().toLowerCase(Locale.ROOT))
                .ifPresent(user -> issue(user.getId(), Purpose.RESET));
    }

    @Transactional
    public void requestVerification(long id) {
        issue(id, Purpose.VERIFY);
    }

    private void issue(long id, Purpose purpose) {
        User user = users.lockAccount(id).orElseThrow();
        if (purpose == Purpose.VERIFY && user.isEmailVerified()) return;
        var now = Instant.now();
        var link = links.findByUserIdAndPurpose(id,purpose).orElseGet(() -> new AccountLink(id,purpose));
        if (!link.canSend(now)) return;
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        link.issue(AuthService.digest(raw),now);
        links.save(link);
        events.publishEvent(new AccountMail.Delivery(user.getEmail(),purpose,raw));
    }

    private ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,"This link has expired or already been used.");
    }

    private User consume(String raw, Purpose purpose) {
        String digest = AuthService.digest(raw);
        User user = links.owner(digest,purpose).flatMap(users::lockAccount).orElseThrow(this::invalid);
        var link = links.findByDigestAndPurpose(digest,purpose).orElseThrow(this::invalid);
        if (link.expired()) throw invalid();
        links.delete(link);
        return user;
    }

    @Transactional
    public void verify(String raw) {
        consume(raw,Purpose.VERIFY).verifyEmail();
    }

    @Transactional
    public void reset(String raw, String password) {
        AuthService.checkLength(password);
        var user = consume(raw,Purpose.RESET);
        user.resetPassword(passwords.encode(password));
        sessions.revokeAll(user.getId());
    }
}

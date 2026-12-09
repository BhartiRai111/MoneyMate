package com.moneymate.auth.service;

import com.moneymate.auth.entity.RefreshToken;
import com.moneymate.auth.repository.RefreshTokenRepository;
import com.moneymate.common.exception.ApiException;
import com.moneymate.config.AppProperties;
import com.moneymate.user.entity.User;
import com.moneymate.user.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    /** A freshly created session: the raw token goes into the cookie, only its hash is stored. */
    public record Issued(String rawToken, RefreshToken entity) {}

    public record Rotated(User user, String newRawToken) {}

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final UserRepository userRepository;
    private final AppProperties props;

    public RefreshTokenService(RefreshTokenRepository repository, UserRepository userRepository, AppProperties props) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.props = props;
    }

    @Transactional
    public Issued issue(User user, String userAgent, String ip) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        Instant now = Instant.now();
        RefreshToken token = new RefreshToken();
        token.setUserId(user.getId());
        token.setTokenHash(hash(raw));
        token.setUserAgent(truncate(userAgent, 300));
        token.setIpAddress(truncate(ip, 45));
        token.setLastUsedAt(now);
        token.setExpiresAt(now.plus(props.jwt().refreshTtl()));
        return new Issued(raw, repository.save(token));
    }

    /** Valid token -> revoke it and hand out a new one (rotation). Anything else -> 401. */
    @Transactional
    public Rotated rotate(String rawToken, String userAgent, String ip) {
        if (rawToken == null || rawToken.isBlank()) {
            throw invalidSession();
        }
        RefreshToken current = repository.findByTokenHash(hash(rawToken)).orElseThrow(RefreshTokenService::invalidSession);
        Instant now = Instant.now();
        if (current.getRevokedAt() != null || current.getExpiresAt().isBefore(now)) {
            throw invalidSession();
        }
        User user = userRepository.findById(current.getUserId()).orElseThrow(RefreshTokenService::invalidSession);
        if (!user.isActive()) {
            throw invalidSession();
        }
        current.setRevokedAt(now);
        Issued next = issue(user, userAgent, ip);
        return new Rotated(user, next.rawToken());
    }

    @Transactional
    public void revoke(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        repository.findByTokenHash(hash(rawToken)).ifPresent(t -> {
            if (t.getRevokedAt() == null) {
                t.setRevokedAt(Instant.now());
            }
        });
    }

    @Transactional
    public void revokeAll(Long userId) {
        repository.revokeAll(userId, Instant.now());
    }

    public static String hash(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    private static ApiException invalidSession() {
        return ApiException.unauthorized("INVALID_SESSION", "Your session has expired. Please log in again.");
    }
}

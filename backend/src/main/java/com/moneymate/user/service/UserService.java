package com.moneymate.user.service;

import com.moneymate.auth.entity.RefreshToken;
import com.moneymate.auth.repository.RefreshTokenRepository;
import com.moneymate.auth.service.RefreshTokenService;
import com.moneymate.common.exception.ApiException;
import com.moneymate.currency.repository.CurrencyRepository;
import com.moneymate.user.dto.ChangePasswordRequest;
import com.moneymate.user.dto.SessionResponse;
import com.moneymate.user.dto.UpdateProfileRequest;
import com.moneymate.user.dto.UserResponse;
import com.moneymate.user.entity.User;
import com.moneymate.user.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final CurrencyRepository currencyRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, CurrencyRepository currencyRepository,
                       RefreshTokenRepository refreshTokenRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.currencyRepository = currencyRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserResponse getMe(Long userId) {
        return UserResponse.from(load(userId));
    }

    @Transactional
    public UserResponse updateMe(Long userId, UpdateProfileRequest request) {
        if (!currencyRepository.existsByCodeAndActiveTrue(request.baseCurrency())) {
            throw ApiException.badRequest("INVALID_CURRENCY", "This currency is not supported.");
        }
        User user = load(userId);
        user.setFullName(request.fullName().trim());
        user.setBaseCurrency(request.baseCurrency());
        user.setTheme(request.theme());
        return UserResponse.from(user);
    }

    /** Wrong current password is a 400 (not 401), so the frontend does not mistake it for an expired session. */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request, String currentRefreshToken) {
        User user = load(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("INVALID_CURRENT_PASSWORD", "Current password is not correct.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        revokeOthers(userId, currentRefreshToken);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> sessions(Long userId, String currentRefreshToken) {
        Long currentId = currentSessionId(currentRefreshToken);
        return refreshTokenRepository.findActive(userId, Instant.now()).stream()
                .map(t -> new SessionResponse(t.getId(), t.getUserAgent(), t.getIpAddress(),
                        t.getCreatedAt(), t.getLastUsedAt(), t.getId().equals(currentId)))
                .toList();
    }

    @Transactional
    public void revokeSession(Long userId, Long sessionId) {
        RefreshToken token = refreshTokenRepository.findById(sessionId)
                .filter(t -> t.getUserId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("SESSION_NOT_FOUND", "Session not found."));
        if (token.getRevokedAt() == null) {
            token.setRevokedAt(Instant.now());
        }
    }

    @Transactional
    public void revokeOthers(Long userId, String currentRefreshToken) {
        Long currentId = currentSessionId(currentRefreshToken);
        if (currentId == null) {
            refreshTokenRepository.revokeAll(userId, Instant.now());
        } else {
            refreshTokenRepository.revokeAllExcept(userId, currentId, Instant.now());
        }
    }

    private Long currentSessionId(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return null;
        }
        return refreshTokenRepository.findByTokenHash(RefreshTokenService.hash(rawRefreshToken))
                .map(RefreshToken::getId).orElse(null);
    }

    private User load(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found."));
    }
}

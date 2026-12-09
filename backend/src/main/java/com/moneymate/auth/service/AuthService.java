package com.moneymate.auth.service;

import com.moneymate.auth.dto.LoginRequest;
import com.moneymate.auth.dto.RegisterRequest;
import com.moneymate.auth.dto.ResetPasswordRequest;
import com.moneymate.auth.entity.EmailVerification;
import com.moneymate.category.service.CategoryService;
import com.moneymate.common.exception.ApiException;
import com.moneymate.user.entity.User;
import com.moneymate.user.repository.UserRepository;
import java.time.Instant;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Methods that count wrong attempts use noRollbackFor = ApiException: we throw an error to the client,
 * but the updated counters (login attempts, OTP attempts) must still be saved.
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    public record LoginResult(User user, String refreshToken) {}

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final RefreshTokenService refreshTokenService;
    private final EmailService emailService;
    private final CategoryService categoryService;

    /** Used for unknown emails so a missing account takes as long to answer as a wrong password. */
    private final String dummyHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, OtpService otpService,
                       RefreshTokenService refreshTokenService, EmailService emailService,
                       CategoryService categoryService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.refreshTokenService = refreshTokenService;
        this.emailService = emailService;
        this.categoryService = categoryService;
        this.dummyHash = passwordEncoder.encode("moneymate-dummy-password");
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void register(RegisterRequest request) {
        String email = normalize(request.email());
        User existing = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null && existing.isEmailVerified()) {
            throw ApiException.conflict("EMAIL_ALREADY_REGISTERED", "An account with this email already exists.");
        }
        // An unverified signup can be retried: update the details and send a fresh code.
        User user = existing != null ? existing : new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);

        otpService.issue(user, EmailVerification.REGISTRATION);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void verifyEmail(String emailInput, String otp) {
        User user = userRepository.findByEmailIgnoreCase(normalize(emailInput)).orElseThrow(OtpService::invalidCode);
        if (user.isEmailVerified()) {
            throw OtpService.invalidCode();
        }
        otpService.verify(user, EmailVerification.REGISTRATION, otp);
        user.setEmailVerified(true);
        categoryService.createDefaults(user.getId());
    }

    /** Silent for unknown or already verified emails, so the endpoint does not reveal which emails exist. */
    @Transactional(noRollbackFor = ApiException.class)
    public void resendOtp(String emailInput) {
        userRepository.findByEmailIgnoreCase(normalize(emailInput))
                .filter(u -> !u.isEmailVerified())
                .ifPresent(u -> otpService.issue(u, EmailVerification.REGISTRATION));
    }

    @Transactional(noRollbackFor = ApiException.class)
    public LoginResult login(LoginRequest request, String userAgent, String ip) {
        Instant now = Instant.now();
        User user = userRepository.findByEmailForUpdate(normalize(request.email())).orElse(null);

        if (user == null || !user.isActive()) {
            passwordEncoder.matches(request.password(), dummyHash);
            throw invalidCredentials();
        }

        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw ApiException.accountLocked(user.getLockedUntil());
        }

        if (LockoutPolicy.isDecayed(user.getLastFailedLoginAt(), user.getLockedUntil(), now)) {
            user.setFailedLoginAttempts((short) 0);
            user.setLockoutLevel((short) 0);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            LockoutPolicy.Result result = LockoutPolicy.onFailure(user.getFailedLoginAttempts(), user.getLockoutLevel());
            user.setFailedLoginAttempts((short) result.attempts());
            user.setLockoutLevel((short) result.level());
            user.setLastFailedLoginAt(now);
            if (result.locked()) {
                Instant until = now.plus(result.lock());
                user.setLockedUntil(until);
                if (result.lock().compareTo(LockoutPolicy.ALERT_FROM) >= 0) {
                    sendAlertSafely(user, until);
                }
                throw ApiException.accountLocked(until);
            }
            throw invalidCredentials();
        }

        // correct password: forget previous failures
        user.setFailedLoginAttempts((short) 0);
        user.setLockoutLevel((short) 0);
        user.setLockedUntil(null);
        user.setLastFailedLoginAt(null);

        if (!user.isEmailVerified()) {
            throw ApiException.forbidden("EMAIL_NOT_VERIFIED", "Please verify your email before logging in.");
        }

        RefreshTokenService.Issued session = refreshTokenService.issue(user, userAgent, ip);
        return new LoginResult(user, session.rawToken());
    }

    /** Rotates the refresh token and returns the user so the caller can issue a new access token. */
    @Transactional
    public LoginResult refresh(String rawRefreshToken, String userAgent, String ip) {
        RefreshTokenService.Rotated rotated = refreshTokenService.rotate(rawRefreshToken, userAgent, ip);
        return new LoginResult(rotated.user(), rotated.newRawToken());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    /** Always succeeds from the caller's view, whether or not the email exists. */
    @Transactional(noRollbackFor = ApiException.class)
    public void forgotPassword(String emailInput) {
        userRepository.findByEmailIgnoreCase(normalize(emailInput))
                .filter(u -> u.isEmailVerified() && u.isActive())
                .ifPresent(u -> {
                    try {
                        otpService.issue(u, EmailVerification.PASSWORD_RESET);
                    } catch (ApiException cooldown) {
                        // a code was sent less than a minute ago; answer the same way
                    }
                });
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void resetPassword(ResetPasswordRequest request) {
        User user = userRepository.findByEmailIgnoreCase(normalize(request.email())).orElseThrow(OtpService::invalidCode);
        otpService.verify(user, EmailVerification.PASSWORD_RESET, request.otp());

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        // proving email ownership unlocks the account (so someone else cannot keep the real owner locked out)
        user.setFailedLoginAttempts((short) 0);
        user.setLockoutLevel((short) 0);
        user.setLockedUntil(null);
        user.setLastFailedLoginAt(null);
        refreshTokenService.revokeAll(user.getId());
    }

    private void sendAlertSafely(User user, Instant until) {
        try {
            emailService.sendSecurityAlert(user.getEmail(), user.getFullName(), until);
        } catch (RuntimeException e) {
            log.error("Could not send security alert email", e);
        }
    }

    private static ApiException invalidCredentials() {
        return ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password.");
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}

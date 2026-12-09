package com.moneymate.auth.service;

import com.moneymate.auth.entity.EmailVerification;
import com.moneymate.auth.repository.EmailVerificationRepository;
import com.moneymate.common.exception.ApiException;
import com.moneymate.config.AppProperties;
import com.moneymate.user.entity.User;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 6-digit email OTP: 5 min expiry, 5 attempts, 60 s resend cooldown, stored hashed, resend invalidates the old code. */
@Service
public class OtpService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmailVerificationRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final AppProperties props;

    public OtpService(EmailVerificationRepository repository, PasswordEncoder passwordEncoder,
                      EmailService emailService, AppProperties props) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
        this.props = props;
    }

    @Transactional(noRollbackFor = ApiException.class)
    public void issue(User user, String purpose) {
        Instant now = Instant.now();

        Optional<EmailVerification> latest = repository.findFirstByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), purpose);
        if (latest.isPresent() && latest.get().getResendAvailableAt().isAfter(now)) {
            long wait = Math.max(1, Duration.between(now, latest.get().getResendAvailableAt()).toSeconds());
            throw ApiException.tooManyRequests("OTP_RESEND_COOLDOWN", "Please wait before requesting another code.", wait);
        }

        repository.invalidateActive(user.getId(), purpose, now);

        String otp = String.format("%06d", RANDOM.nextInt(1_000_000));
        EmailVerification verification = new EmailVerification();
        verification.setUserId(user.getId());
        verification.setPurpose(purpose);
        verification.setOtpHash(passwordEncoder.encode(otp));
        verification.setExpiresAt(now.plus(props.otp().ttl()));
        verification.setResendAvailableAt(now.plus(props.otp().resendCooldown()));
        repository.save(verification);

        emailService.sendOtp(user.getEmail(), user.getFullName(), otp, purpose, props.otp().ttl().toMinutes());
    }

    /** Throws if the code is wrong, expired or out of attempts. Wrong guesses are counted even though we throw. */
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(User user, String purpose, String otp) {
        Instant now = Instant.now();

        EmailVerification verification = repository
                .findFirstByUserIdAndPurposeAndUsedAtIsNullAndInvalidatedAtIsNullOrderByCreatedAtDesc(user.getId(), purpose)
                .orElseThrow(OtpService::invalidCode);

        if (verification.getExpiresAt().isBefore(now)) {
            throw ApiException.badRequest("OTP_EXPIRED", "This code has expired. Request a new one.");
        }
        if (verification.getAttempts() >= props.otp().maxAttempts()) {
            throw ApiException.badRequest("OTP_ATTEMPTS_EXCEEDED", "Too many wrong attempts. Request a new code.");
        }
        if (!passwordEncoder.matches(otp, verification.getOtpHash())) {
            verification.setAttempts((short) (verification.getAttempts() + 1));
            throw invalidCode();
        }
        verification.setUsedAt(now);
    }

    public static ApiException invalidCode() {
        return ApiException.badRequest("OTP_INVALID", "The code is not correct.");
    }
}

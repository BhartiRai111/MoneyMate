package com.moneymate.auth.service;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** Development only (app.mail.enabled=false): prints the email instead of sending it. */
@Service
@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "false", matchIfMissing = true)
public class LoggingEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailService.class);

    @Override
    public void sendOtp(String to, String name, String otp, String purpose, long validMinutes) {
        log.warn("[DEV EMAIL] To: {} | {} code: {} (valid {} min)", to, purpose, otp, validMinutes);
    }

    @Override
    public void sendSecurityAlert(String to, String name, Instant lockedUntil) {
        log.warn("[DEV EMAIL] To: {} | Security alert: account locked until {}", to, lockedUntil);
    }
}

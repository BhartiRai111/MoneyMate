package com.moneymate.auth.service;

import java.time.Instant;

public interface EmailService {

    void sendOtp(String to, String name, String otp, String purpose, long validMinutes);

    void sendSecurityAlert(String to, String name, Instant lockedUntil);
}

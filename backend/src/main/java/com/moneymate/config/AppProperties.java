package com.moneymate.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Typed view of the "app.*" section in application.yml. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cookie cookie, Otp otp, Cors cors, Mail mail, Rates rates) {

    public record Jwt(String secret, Duration accessTtl, Duration refreshTtl) {}

    public record Cookie(boolean secure, String sameSite) {}

    public record Otp(Duration ttl, Duration resendCooldown, int maxAttempts) {}

    public record Cors(String allowedOrigin) {}

    public record Mail(boolean enabled, String from) {}

    /** Live exchange-rate provider; a stored rate older than `freshness` is refreshed before use. */
    public record Rates(String url, Duration freshness) {}
}

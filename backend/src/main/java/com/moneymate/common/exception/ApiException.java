package com.moneymate.common.exception;

import java.time.Instant;
import org.springframework.http.HttpStatus;

/** Business error that is returned to the client as a consistent JSON body. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final Instant lockedUntil;
    private final Long retryAfterSeconds;

    private ApiException(HttpStatus status, String code, String message, Instant lockedUntil, Long retryAfterSeconds) {
        super(message);
        this.status = status;
        this.code = code;
        this.lockedUntil = lockedUntil;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message, null, null);
    }

    public static ApiException unauthorized(String code, String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, code, message, null, null);
    }

    public static ApiException forbidden(String code, String message) {
        return new ApiException(HttpStatus.FORBIDDEN, code, message, null, null);
    }

    public static ApiException notFound(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message, null, null);
    }

    public static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message, null, null);
    }

    public static ApiException serviceUnavailable(String code, String message) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, code, message, null, null);
    }

    public static ApiException tooManyRequests(String code, String message, long retryAfterSeconds) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, code, message, null, retryAfterSeconds);
    }

    public static ApiException accountLocked(Instant lockedUntil) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "ACCOUNT_LOCKED",
                "Too many wrong attempts. Try again later.", lockedUntil, null);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}

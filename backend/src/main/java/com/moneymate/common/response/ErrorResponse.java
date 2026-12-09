package com.moneymate.common.response;

import java.time.Instant;
import java.util.Map;

/** The single error shape returned by every endpoint. Fields that do not apply are null. */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors,
        Instant lockedUntil,
        Long retryAfterSeconds) {
}

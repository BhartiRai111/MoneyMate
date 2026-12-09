package com.moneymate.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Progressive login lockout (pure logic, no Spring):
 *
 * <pre>
 * lockout_level 0: 3 wrong attempts -> locked 30 seconds
 * lockout_level 1: 2 wrong attempts -> locked 30 minutes
 * lockout_level 2: 1 wrong attempt  -> locked 1 hour
 * lockout_level 3: 1 wrong attempt  -> locked 1 day (and stays at level 3)
 * </pre>
 *
 * The stored level is the level of the NEXT lock. A successful login or password reset resets it to 0,
 * and 24 hours without any failure or lock also resets it.
 */
public final class LockoutPolicy {

    public record Level(int attemptsAllowed, Duration lockDuration) {}

    /** What to store after a wrong password. {@code lock} is null when the account is not locked yet. */
    public record Result(int attempts, int level, Duration lock) {
        public boolean locked() {
            return lock != null;
        }
    }

    private static final List<Level> LEVELS = List.of(
            new Level(3, Duration.ofSeconds(30)),
            new Level(2, Duration.ofMinutes(30)),
            new Level(1, Duration.ofHours(1)),
            new Level(1, Duration.ofDays(1)));

    public static final Duration DECAY_AFTER = Duration.ofHours(24);
    public static final Duration ALERT_FROM = Duration.ofMinutes(30);

    private LockoutPolicy() {
    }

    public static Result onFailure(int attempts, int level) {
        int current = Math.min(Math.max(level, 0), LEVELS.size() - 1);
        Level config = LEVELS.get(current);
        int next = attempts + 1;
        if (next >= config.attemptsAllowed()) {
            return new Result(0, Math.min(current + 1, LEVELS.size() - 1), config.lockDuration());
        }
        return new Result(next, current, null);
    }

    /** True when the last failure / lock ended more than 24 hours ago, so counters can start from zero. */
    public static boolean isDecayed(Instant lastFailedAt, Instant lockedUntil, Instant now) {
        Instant reference = lastFailedAt;
        if (lockedUntil != null && (reference == null || lockedUntil.isAfter(reference))) {
            reference = lockedUntil;
        }
        return reference != null && reference.isBefore(now.minus(DECAY_AFTER));
    }
}

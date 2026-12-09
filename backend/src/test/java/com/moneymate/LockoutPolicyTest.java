package com.moneymate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.moneymate.auth.service.LockoutPolicy;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class LockoutPolicyTest {

    @Test
    void firstTwoWrongAttemptsDoNotLock() {
        LockoutPolicy.Result first = LockoutPolicy.onFailure(0, 0);
        assertFalse(first.locked());
        assertEquals(1, first.attempts());
        LockoutPolicy.Result second = LockoutPolicy.onFailure(first.attempts(), first.level());
        assertFalse(second.locked());
        assertEquals(2, second.attempts());
    }

    @Test
    void escalatesThroughAllLevels() {
        int attempts = 0;
        int level = 0;
        Duration[] expectedLocks = {Duration.ofSeconds(30), Duration.ofMinutes(30), Duration.ofHours(1), Duration.ofDays(1), Duration.ofDays(1)};
        int[] wrongAttemptsNeeded = {3, 2, 1, 1, 1};
        for (int i = 0; i < expectedLocks.length; i++) {
            LockoutPolicy.Result result = null;
            for (int n = 0; n < wrongAttemptsNeeded[i]; n++) {
                assertNull(result == null ? null : result.lock(), "must not lock before the last attempt");
                result = LockoutPolicy.onFailure(attempts, level);
                attempts = result.attempts();
                level = result.level();
            }
            assertTrue(result.locked());
            assertEquals(expectedLocks[i], result.lock());
            assertEquals(0, result.attempts());
        }
        assertEquals(3, level);
    }

    @Test
    void decayStartsFromLastFailureOrLockEnd() {
        Instant now = Instant.parse("2026-12-09T10:00:00Z");
        assertFalse(LockoutPolicy.isDecayed(null, null, now));
        assertFalse(LockoutPolicy.isDecayed(now.minus(Duration.ofHours(23)), null, now));
        assertTrue(LockoutPolicy.isDecayed(now.minus(Duration.ofHours(25)), null, now));
        // a 1-day lock that ended 1 hour ago must not reset the level yet
        assertFalse(LockoutPolicy.isDecayed(now.minus(Duration.ofHours(25)), now.minus(Duration.ofHours(1)), now));
        assertTrue(LockoutPolicy.isDecayed(now.minus(Duration.ofHours(60)), now.minus(Duration.ofHours(30)), now));
    }
}

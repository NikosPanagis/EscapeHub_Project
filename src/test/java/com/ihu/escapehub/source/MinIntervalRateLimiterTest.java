package com.ihu.escapehub.source;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinIntervalRateLimiterTest {

    private static final Duration ONE_SECOND = Duration.ofSeconds(1);

    private long now;
    private final List<Duration> sleeps = new ArrayList<>();

    private MinIntervalRateLimiter limiter(Duration interval) {
        return new MinIntervalRateLimiter(interval, () -> now, d -> {
            sleeps.add(d);
            now += d.toNanos();
        });
    }

    @Test
    void firstCall_doesNotWait() {
        limiter(ONE_SECOND).acquire();

        assertTrue(sleeps.isEmpty());
    }

    @Test
    void immediateSecondCall_waitsTheWholeInterval() {
        MinIntervalRateLimiter limiter = limiter(ONE_SECOND);

        limiter.acquire();
        limiter.acquire();

        assertEquals(List.of(ONE_SECOND), sleeps);
    }

    @Test
    void secondCallAfterPartOfInterval_waitsOnlyTheRest() {
        MinIntervalRateLimiter limiter = limiter(ONE_SECOND);

        limiter.acquire();
        now += Duration.ofMillis(400).toNanos();
        limiter.acquire();

        assertEquals(List.of(Duration.ofMillis(600)), sleeps);
    }

    @Test
    void secondCallAfterIntervalPassed_doesNotWait() {
        MinIntervalRateLimiter limiter = limiter(ONE_SECOND);

        limiter.acquire();
        now += Duration.ofMillis(1500).toNanos();
        limiter.acquire();

        assertTrue(sleeps.isEmpty());
    }

    @Test
    void threeQuickCalls_areSpacedByTheInterval() {
        MinIntervalRateLimiter limiter = limiter(ONE_SECOND);

        limiter.acquire();
        limiter.acquire();
        limiter.acquire();

        assertEquals(List.of(ONE_SECOND, ONE_SECOND), sleeps);
        assertEquals(Duration.ofSeconds(2).toNanos(), now);
    }

    @Test
    void negativeInterval_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MinIntervalRateLimiter(Duration.ofMillis(-1)));
    }

    @Test
    void interruptedWhileWaiting_restoresInterruptFlag() {
        MinIntervalRateLimiter limiter = new MinIntervalRateLimiter(ONE_SECOND, () -> 0L, d -> {
            throw new InterruptedException();
        });
        limiter.acquire();

        try {
            assertThrows(IllegalStateException.class, limiter::acquire);
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }
}

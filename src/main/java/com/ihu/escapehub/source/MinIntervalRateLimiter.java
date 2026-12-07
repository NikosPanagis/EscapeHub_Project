package com.ihu.escapehub.source;

import java.time.Duration;
import java.util.function.LongSupplier;

public class MinIntervalRateLimiter {

    @FunctionalInterface
    public interface Sleeper {
        void sleep(Duration duration) throws InterruptedException;
    }

    private final long minIntervalNanos;
    private final LongSupplier nanoClock;
    private final Sleeper sleeper;
    private boolean hasCalledBefore;
    private long lastCallNanos;

    public MinIntervalRateLimiter(Duration minInterval) {
        this(minInterval, System::nanoTime, Thread::sleep);
    }

    MinIntervalRateLimiter(Duration minInterval, LongSupplier nanoClock, Sleeper sleeper) {
        if (minInterval == null || minInterval.isNegative()) {
            throw new IllegalArgumentException("minInterval must be zero or positive");
        }
        this.minIntervalNanos = minInterval.toNanos();
        this.nanoClock = nanoClock;
        this.sleeper = sleeper;
    }

    public synchronized void acquire() {
        long now = nanoClock.getAsLong();
        if (hasCalledBefore) {
            long waitNanos = lastCallNanos + minIntervalNanos - now;
            if (waitNanos > 0) {
                try {
                    sleeper.sleep(Duration.ofNanos(waitNanos));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for the rate limit", e);
                }
                now = nanoClock.getAsLong();
            }
        }
        lastCallNanos = now;
        hasCalledBefore = true;
    }
}

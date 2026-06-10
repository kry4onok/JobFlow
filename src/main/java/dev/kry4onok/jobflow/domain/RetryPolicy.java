package dev.kry4onok.jobflow.domain;

import java.time.Duration;
import java.util.Objects;

public class RetryPolicy {

    private final Duration baseDelay;
    private final Duration maxDelay;

    public RetryPolicy(Duration baseDelay, Duration maxDelay) {
        this.baseDelay = requirePositive(baseDelay, "baseDelay");
        this.maxDelay = requirePositive(maxDelay, "maxDelay");

        if (this.maxDelay.compareTo(this.baseDelay) < 0) {
            throw new DomainException("maxDelay must be greater than or equal to baseDelay");
        }
    }

    public Duration delayForAttempt(int nextAttempt) {
        if (nextAttempt < 1) {
            throw new DomainException("nextAttempt must be positive");
        }

        long multiplier = 1L << Math.min(nextAttempt - 1, 30);
        Duration delay = baseDelay.multipliedBy(multiplier);
        return delay.compareTo(maxDelay) > 0 ? maxDelay : delay;
    }

    private static Duration requirePositive(Duration duration, String name) {
        Objects.requireNonNull(duration, name + " cannot be null");
        if (duration.isZero() || duration.isNegative()) {
            throw new DomainException(name + " must be positive");
        }
        return duration;
    }
}

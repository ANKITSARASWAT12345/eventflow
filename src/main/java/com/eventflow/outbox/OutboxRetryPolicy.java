package com.eventflow.outbox;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

@Component
public class OutboxRetryPolicy {

    private final int maxAttempts;
    private final Duration initialDelay;
    private final int multiplier;

    public OutboxRetryPolicy(
            @Value("${eventflow.outbox.retry.max-attempts:5}")
            int maxAttempts,

            @Value("${eventflow.outbox.retry.initial-delay:20s}")
            Duration initialDelay,

            @Value("${eventflow.outbox.retry.multiplier:2}")
            int multiplier
    ) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException(
                    "Maximum attempts must be at least 1"
            );
        }

        if (initialDelay == null || initialDelay.isZero()
                || initialDelay.isNegative()) {
            throw new IllegalArgumentException(
                    "Initial retry delay must be positive"
            );
        }

        if (multiplier <= 1) {
            throw new IllegalArgumentException(
                    "Retry multiplier must be greater than 1"
            );
        }

        this.maxAttempts = maxAttempts;
        this.initialDelay = initialDelay;
        this.multiplier = multiplier;
    }

    public boolean hasExhausted(int nextAttempt) {
        return nextAttempt >= maxAttempts;
    }

    public Instant calculateNextRetryAt(
            int nextAttempt,
            Instant now
    ) {
        if (hasExhausted(nextAttempt)) {
            return null;
        }

        long multiplierValue =
                (long) Math.pow(multiplier, nextAttempt - 1);

        Duration delay = initialDelay.multipliedBy(multiplierValue);

        return now.plus(delay);
    }

}

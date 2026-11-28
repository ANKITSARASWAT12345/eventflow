package com.eventflow.outbox;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class OutboxRetryPolicyTest {

    private final OutboxRetryPolicy retryPolicy =
            new OutboxRetryPolicy(
                    5,
                    Duration.ofSeconds(20),
                    2
            );

    private final Instant now =
            Instant.parse("2026-11-28T10:00:00Z");

    @Test
    void shouldCalculateExponentialRetryDelay() {

        assertEquals(
                now.plusSeconds(20),
                retryPolicy.calculateNextRetryAt(1, now)
        );

        assertEquals(
                now.plusSeconds(40),
                retryPolicy.calculateNextRetryAt(2, now)
        );

        assertEquals(
                now.plusSeconds(80),
                retryPolicy.calculateNextRetryAt(3, now)
        );

        assertEquals(
                now.plusSeconds(160),
                retryPolicy.calculateNextRetryAt(4, now)
        );
    }

    @Test
    void shouldReturnNullWhenMaximumAttemptsAreExhausted() {

        assertNull(
                retryPolicy.calculateNextRetryAt(5, now)
        );
    }

    @Test
    void shouldIdentifyWhenMaximumAttemptsAreExhausted() {

        assertFalse(retryPolicy.hasExhausted(1));
        assertFalse(retryPolicy.hasExhausted(4));

        assertTrue(retryPolicy.hasExhausted(5));
        assertTrue(retryPolicy.hasExhausted(6));
    }


    @Test
    void shouldRejectInvalidMaximumAttempts() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new OutboxRetryPolicy(
                        0, Duration.ofSeconds(20), 2
                )
        );
    }

    @Test
    void shouldRejectInvalidInitialDelay() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new OutboxRetryPolicy(
                        5, Duration.ZERO, 2
                )
        );
    }

    @Test
    void shouldRejectInvalidMultiplier() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new OutboxRetryPolicy(
                        5, Duration.ofSeconds(20), 1
                )
        );
    }

}

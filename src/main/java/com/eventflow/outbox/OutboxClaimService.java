package com.eventflow.outbox;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Service
public class OutboxClaimService {



    private final EventOutboxRepository outboxRepository;

    private final Duration leaseDuration;

    public OutboxClaimService(
            EventOutboxRepository outboxRepository,
            @Value("${eventflow.outbox.worker.lease-duration:2m}")
            Duration leaseDuration
    ) {
        if (leaseDuration == null || leaseDuration.isZero()
                || leaseDuration.isNegative()) {
            throw new IllegalArgumentException(
                    "Lease duration must be positive"
            );
        }

        this.outboxRepository = outboxRepository;
        this.leaseDuration = leaseDuration;
    }

    @Transactional
    public List<EventOutbox> claimPendingEvents(int batchSize) {

        if (batchSize <= 0) {
            throw new IllegalArgumentException("Batch size must be greater than zero");
        }

        List<EventOutbox> events = outboxRepository.claimPendingEvents(
                Instant.now(),
                batchSize
        );

        for (EventOutbox event : events) {
            event.markProcessing();
        }

        return events;
    }

    @Transactional
    public int recoverExpiredClaims() {

        Instant leaseExpiry = Instant.now().minus(leaseDuration);

        List<EventOutbox> expiredEvents =
                outboxRepository.findExpiredClaims(leaseExpiry);

        for (EventOutbox event : expiredEvents) {
            event.recoverExpiredClaim();
        }

        return expiredEvents.size();
    }
}

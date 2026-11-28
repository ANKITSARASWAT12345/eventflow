package com.eventflow.outbox;


import com.eventflow.common.exception.EventNotFoundException;
import com.eventflow.event.domain.WebhookEvent;
import com.eventflow.event.persistence.WebhookEventRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class OutboxCompletionService {


    private  final EventOutboxRepository outboxRepository;
    private final WebhookEventRepository webhookEventRepository;
    private final OutboxRetryPolicy retryPolicy;



    public OutboxCompletionService(
            EventOutboxRepository outboxRepository,
            WebhookEventRepository webhookEventRepository,
            OutboxRetryPolicy retryPolicy
    ) {

        this.outboxRepository = outboxRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.retryPolicy = retryPolicy;


    }



    @Transactional
    public boolean markPublished(UUID eventId, UUID claimToken) {

        int updated = outboxRepository.markPublishedIfClaimed(
                eventId,
                claimToken,
                Instant.now()
        );

        if (updated != 1) {
            return false;
        }

        WebhookEvent event = webhookEventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        event.markPublished();

        return true;
    }




    @Transactional
    public boolean markFailure(
            UUID eventId,
            UUID claimToken,
            int currentAttempts,
            String error
    ) {
        int nextAttempt = currentAttempts + 1;

        Instant now = Instant.now();

        boolean exhausted = retryPolicy.hasExhausted(nextAttempt);

        Instant nextRetryAt =
                retryPolicy.calculateNextRetryAt(nextAttempt, now);

        String nextStatus = exhausted ? "FAILED" : "PENDING";

        int updated = outboxRepository.markFailureIfClaimed(
                eventId,
                claimToken,
                error,
                nextStatus,
                nextRetryAt
        );

        if (updated != 1) {
            return false;
        }

        if (exhausted) {
            WebhookEvent event = webhookEventRepository.findById(eventId)
                    .orElseThrow(() -> new EventNotFoundException(eventId));

            event.markFailed();
        }

        return true;
    }




}

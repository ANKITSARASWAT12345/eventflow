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



    public OutboxCompletionService(
            EventOutboxRepository outboxRepository,
            WebhookEventRepository webhookEventRepository
    ) {

        this.outboxRepository = outboxRepository;
        this.webhookEventRepository = webhookEventRepository;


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

        Instant nextRetryAt = null;

        if (nextAttempt < 5) {
            long delaySeconds =
                    (long) Math.pow(2, nextAttempt) * 10;

            nextRetryAt = Instant.now().plusSeconds(delaySeconds);
        }

        int updated = outboxRepository.markFailureIfClaimed(
                eventId,
                claimToken,
                error,
                nextRetryAt
        );

        if (updated != 1) {
            return false;
        }

        if (nextAttempt >= 5) {

            WebhookEvent event = webhookEventRepository.findById(eventId)
                    .orElseThrow(() -> new EventNotFoundException(eventId));

            event.markFailed();
        }

        return true;
    }



}

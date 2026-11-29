
package com.eventflow.event.application;

import com.eventflow.common.exception.EventNotFoundException;
import com.eventflow.event.api.CreateEventRequest;
import com.eventflow.event.api.EventPageResponse;
import com.eventflow.event.api.EventResponse;
import com.eventflow.event.domain.WebhookEvent;
import com.eventflow.event.persistence.WebhookEventRepository;
import com.eventflow.outbox.EventOutbox;
import com.eventflow.outbox.EventOutboxRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Service
public class EventService {

    private static final int MAX_PAGE_SIZE = 100;

    private static final Set<String> ALLOWED_STATUSES =
            Set.of("ACCEPTED", "PUBLISHED", "FAILED");

    private final WebhookEventRepository webhookEventRepository;
    private final EventOutboxRepository eventOutboxRepository;

    public EventService(
            WebhookEventRepository webhookEventRepository,
            EventOutboxRepository eventOutboxRepository) {

        this.webhookEventRepository = webhookEventRepository;
        this.eventOutboxRepository = eventOutboxRepository;
    }

    @Transactional
    public EventResponse createEvent(CreateEventRequest request) {

        if (!request.payload().isObject()) {
            throw new IllegalArgumentException(
                    "Event payload must be a JSON object"
            );
        }

        WebhookEvent event = new WebhookEvent(
                request.eventType(),
                request.payload()
        );

        WebhookEvent saved = webhookEventRepository.saveAndFlush(event);

        EventOutbox outbox = new EventOutbox(
                saved.getEventId(),
                saved.getEventType(),
                saved.getPayload()
        );

        eventOutboxRepository.save(outbox);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public EventResponse getEvent(UUID eventId) {

        WebhookEvent event = webhookEventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        return toResponse(event);
    }

    @Transactional
    public void replayEvent(UUID eventId) {

        EventOutbox outbox = eventOutboxRepository.findByEventId(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        WebhookEvent event = webhookEventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));

        outbox.replay();
        event.markAcceptedForReplay();

        eventOutboxRepository.save(outbox);
    }

    @Transactional(readOnly = true)
    public EventPageResponse listEvents(
            int page,
            int size,
            String eventType,
            UUID eventId,
            String status) {

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and " + MAX_PAGE_SIZE
            );
        }

        String normalizedEventType =
                eventType == null || eventType.isBlank()
                        ? null
                        : eventType.trim();

        String normalizedStatus =
                status == null || status.isBlank()
                        ? null
                        : status.trim().toUpperCase();

        if (normalizedStatus != null
                && !ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException(
                    "Invalid event status. Allowed values: "
                            + ALLOWED_STATUSES
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Specification<WebhookEvent> filters = (root, query, criteriaBuilder) -> {
            var predicates = new java.util.ArrayList<
                    jakarta.persistence.criteria.Predicate>();

            if (normalizedEventType != null) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("eventType")),
                        "%" + normalizedEventType.toLowerCase() + "%"
                ));
            }
            if (eventId != null) {
                predicates.add(criteriaBuilder.equal(
                        root.get("eventId"), eventId
                ));
            }
            if (normalizedStatus != null) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.upper(root.get("status")),
                        normalizedStatus
                ));
            }

            return criteriaBuilder.and(predicates.toArray(
                    jakarta.persistence.criteria.Predicate[]::new));
        };

        Page<WebhookEvent> eventPage =
                webhookEventRepository.findAll(filters, pageable);

        return new EventPageResponse(
                eventPage.getContent()
                        .stream()
                        .map(this::toResponse)
                        .toList(),
                eventPage.getNumber(),
                eventPage.getSize(),
                eventPage.getTotalElements(),
                eventPage.getTotalPages()
        );
    }

    private EventResponse toResponse(WebhookEvent event) {

        return new EventResponse(
                event.getEventId(),
                event.getEventType(),
                event.getPayload(),
                event.getStatus(),
                event.getCreatedAt()
        );
    }
}

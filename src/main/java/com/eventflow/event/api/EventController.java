
package com.eventflow.event.api;

import com.eventflow.event.application.EventService;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(
            @Valid @RequestBody CreateEventRequest request) {

        return eventService.createEvent(request);
    }

    @GetMapping
    public EventPageResponse listEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) UUID eventId,
            @RequestParam(required = false) String status) {

        return eventService.listEvents(
                page,
                size,
                eventType,
                eventId,
                status
        );
    }

    @GetMapping("/{eventId}")
    public EventResponse getEvent(@PathVariable UUID eventId) {
        return eventService.getEvent(eventId);
    }

    @PostMapping("/{eventId}/replay")
    @ResponseStatus(HttpStatus.OK)
    public void replayEvent(@PathVariable UUID eventId) {
        eventService.replayEvent(eventId);
    }
}

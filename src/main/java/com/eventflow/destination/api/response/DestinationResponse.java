
package com.eventflow.destination.api.response;

import com.eventflow.destination.domain.Destination;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record DestinationResponse(
        UUID destinationId,
        String name,
        String url,
        String description,
        boolean enabled,
        Set<String> eventTypes,
        Instant createdAt,
        Instant updatedAt
) {

    public static DestinationResponse from(Destination destination) {
        return new DestinationResponse(
                destination.getDestinationId(),
                destination.getName(),
                destination.getUrl(),
                destination.getDescription(),
                destination.isEnabled(),
                destination.getEventTypes(),
                destination.getCreatedAt(),
                destination.getUpdatedAt()
        );
    }
}

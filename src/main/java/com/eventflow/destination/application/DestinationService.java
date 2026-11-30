
package com.eventflow.destination.application;

import com.eventflow.destination.api.request.CreateDestinationRequest;
import com.eventflow.destination.api.request.UpdateDestinationRequest;
import com.eventflow.destination.domain.Destination;
import com.eventflow.destination.persistence.DestinationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class DestinationService {

    private final DestinationRepository destinationRepository;

    public DestinationService(DestinationRepository destinationRepository) {
        this.destinationRepository = destinationRepository;
    }

    public Destination create(CreateDestinationRequest request) {

        validateUrl(request.url());

        Destination destination = new Destination(
                normalizeName(request.name()),
                normalizeUrl(request.url()),
                normalizeDescription(request.description()),
                normalizeEventTypes(request.eventTypes())
        );

        return destinationRepository.save(destination);
    }

    @Transactional(readOnly = true)
    public List<Destination> findAll() {
        return destinationRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Destination findById(UUID destinationId) {
        return destinationRepository.findById(destinationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Destination not found: " + destinationId
                ));
    }

    public Destination update(
            UUID destinationId,
            UpdateDestinationRequest request
    ) {

        validateUrl(request.url());

        Destination destination = findById(destinationId);

        destination.updateDetails(
                normalizeName(request.name()),
                normalizeUrl(request.url()),
                normalizeDescription(request.description()),
                normalizeEventTypes(request.eventTypes())
        );

        return destinationRepository.save(destination);
    }

    public Destination updateStatus(UUID destinationId, boolean enabled) {

        Destination destination = findById(destinationId);
        destination.updateStatus(enabled);

        return destinationRepository.save(destination);
    }

    private void validateUrl(String value) {

        try {
            URI uri = URI.create(value.trim());

            String scheme = uri.getScheme();

            if (scheme == null
                    || !(scheme.equalsIgnoreCase("http")
                    || scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null
                    || uri.getUserInfo() != null) {

                throw new IllegalArgumentException("Invalid destination URL");
            }

        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Destination URL must be a valid HTTP or HTTPS URL"
            );
        }
    }

    private String normalizeUrl(String value) {
        return value.trim();
    }

    private String normalizeName(String value) {
        return value.trim();
    }

    private String normalizeDescription(String value) {
        return value == null || value.isBlank()
                ? null
                : value.trim();
    }

    private Set<String> normalizeEventTypes(Set<String> eventTypes) {

        return eventTypes.stream()
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }
}

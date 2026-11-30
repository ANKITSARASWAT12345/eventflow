
package com.eventflow.destination.api;

import com.eventflow.destination.api.request.CreateDestinationRequest;
import com.eventflow.destination.api.request.UpdateDestinationRequest;
import com.eventflow.destination.api.request.UpdateDestinationStatusRequest;
import com.eventflow.destination.api.response.DestinationResponse;
import com.eventflow.destination.application.DestinationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/destinations")
public class DestinationController {

    private final DestinationService destinationService;

    public DestinationController(DestinationService destinationService) {
        this.destinationService = destinationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DestinationResponse create(
            @Valid @RequestBody CreateDestinationRequest request
    ) {
        return DestinationResponse.from(
                destinationService.create(request)
        );
    }

    @GetMapping
    public List<DestinationResponse> findAll() {
        return destinationService.findAll()
                .stream()
                .map(DestinationResponse::from)
                .toList();
    }

    @GetMapping("/{destinationId}")
    public DestinationResponse findById(
            @PathVariable UUID destinationId
    ) {
        return DestinationResponse.from(
                destinationService.findById(destinationId)
        );
    }

    @PutMapping("/{destinationId}")
    public DestinationResponse update(
            @PathVariable UUID destinationId,
            @Valid @RequestBody UpdateDestinationRequest request
    ) {
        return DestinationResponse.from(
                destinationService.update(destinationId, request)
        );
    }

    @PatchMapping("/{destinationId}/status")
    public DestinationResponse updateStatus(
            @PathVariable UUID destinationId,
            @Valid @RequestBody UpdateDestinationStatusRequest request
    ) {
        return DestinationResponse.from(
                destinationService.updateStatus(
                        destinationId,
                        request.enabled()
                )
        );
    }
}

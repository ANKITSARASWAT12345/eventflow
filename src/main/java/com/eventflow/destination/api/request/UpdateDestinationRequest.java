
package com.eventflow.destination.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record UpdateDestinationRequest(

        @NotBlank
        @Size(max = 100)
        String name,

        @NotBlank
        @Size(max = 2048)
        String url,

        @Size(max = 500)
        String description,

        @NotEmpty
        Set<@NotBlank @Size(max = 120) String> eventTypes

) {
}

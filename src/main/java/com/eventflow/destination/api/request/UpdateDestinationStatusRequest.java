
package com.eventflow.destination.api.request;

import jakarta.validation.constraints.NotNull;

public record UpdateDestinationStatusRequest(

        @NotNull
        Boolean enabled

) {
}

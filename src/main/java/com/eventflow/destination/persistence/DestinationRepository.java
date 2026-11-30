
package com.eventflow.destination.persistence;

import com.eventflow.destination.domain.Destination;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DestinationRepository
        extends JpaRepository<Destination, UUID> {

    @Override
    @EntityGraph(attributePaths = "eventTypes")
    List<Destination> findAll();

    @Override
    @EntityGraph(attributePaths = "eventTypes")
    Optional<Destination> findById(UUID destinationId);
}

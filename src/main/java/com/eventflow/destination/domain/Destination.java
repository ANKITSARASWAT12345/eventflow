
package com.eventflow.destination.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "webhook_destinations")
public class Destination {

    @Id
    @Column(name = "destination_id", nullable = false, updatable = false)
    private UUID destinationId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private boolean enabled = true;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "destination_event_types",
            joinColumns = @JoinColumn(name = "destination_id")
    )
    @Column(name = "event_type", nullable = false, length = 120)
    private Set<String> eventTypes = new HashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Destination() {
    }

    public Destination(
            String name,
            String url,
            String description,
            Set<String> eventTypes
    ) {
        this.destinationId = UUID.randomUUID();
        this.name = name;
        this.url = url;
        this.description = description;
        this.eventTypes = new HashSet<>(eventTypes);
        this.enabled = true;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void updateDetails(
            String name,
            String url,
            String description,
            Set<String> eventTypes
    ) {
        this.name = name;
        this.url = url;
        this.description = description;
        this.eventTypes.clear();
        this.eventTypes.addAll(eventTypes);
    }

    public void updateStatus(boolean enabled) {
        this.enabled = enabled;
    }

    public UUID getDestinationId() {
        return destinationId;
    }

    public String getName() {
        return name;
    }

    public String getUrl() {
        return url;
    }

    public String getDescription() {
        return description;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Set<String> getEventTypes() {
        return Set.copyOf(eventTypes);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

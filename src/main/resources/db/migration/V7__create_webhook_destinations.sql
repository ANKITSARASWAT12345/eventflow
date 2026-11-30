
CREATE TABLE webhook_destinations (
                                      destination_id UUID PRIMARY KEY,
                                      name VARCHAR(100) NOT NULL,
                                      url VARCHAR(2048) NOT NULL,
                                      description VARCHAR(500),
                                      enabled BOOLEAN NOT NULL DEFAULT TRUE,
                                      created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                      updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                      CONSTRAINT chk_destination_name
                                          CHECK (LENGTH(TRIM(name)) > 0),

                                      CONSTRAINT chk_destination_url
                                          CHECK (url ~* '^https?://')
    );

CREATE TABLE destination_event_types (
                                         destination_id UUID NOT NULL,
                                         event_type VARCHAR(120) NOT NULL,

                                         CONSTRAINT pk_destination_event_types
                                             PRIMARY KEY (destination_id, event_type),

                                         CONSTRAINT fk_destination_event_types_destination
                                             FOREIGN KEY (destination_id)
                                                 REFERENCES webhook_destinations(destination_id)
                                                 ON DELETE CASCADE,

                                         CONSTRAINT chk_destination_event_type
                                             CHECK (LENGTH(TRIM(event_type)) > 0)
);

CREATE INDEX idx_webhook_destinations_created_at
    ON webhook_destinations(created_at DESC);

CREATE INDEX idx_webhook_destinations_enabled
    ON webhook_destinations(enabled);

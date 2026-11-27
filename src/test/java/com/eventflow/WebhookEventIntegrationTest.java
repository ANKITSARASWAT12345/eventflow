
package com.eventflow;

import com.eventflow.outbox.*;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "eventflow.outbox.worker.enabled=false"
})
@AutoConfigureMockMvc
@Testcontainers
class WebhookEventIntegrationTest {

    @Container
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine")
                    .withDatabaseName("eventflow_test")
                    .withUsername("eventflow")
                    .withPassword("test_password");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OutboxClaimService claimService;

    @Autowired
    private OutboxCompletionService completionService;

    @Test
    void createEventShouldSaveEventAndOutboxRecord() throws Exception {

        String requestBody = """
                {
                  "eventType": "order.created",
                  "payload": {
                    "orderId": "ORD-101"
                  }
                }
                """;

        String response = mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.eventId").exists())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String eventId = com.jayway.jsonpath.JsonPath.read(
                response, "$.eventId"
        );

        Integer eventCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM webhook_events WHERE event_id = ?",
                Integer.class,
                java.util.UUID.fromString(eventId)
        );

        Integer outboxCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM event_outbox WHERE event_id = ?",
                Integer.class,
                java.util.UUID.fromString(eventId)
        );

        String outboxStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM event_outbox WHERE event_id = ?",
                String.class,
                java.util.UUID.fromString(eventId)
        );

        String eventStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM webhook_events WHERE event_id = ?",
                String.class,
                UUID.fromString(eventId)
        );

        assertEquals(1, eventCount,
                "Exactly one event should be saved");

        assertEquals(1, outboxCount,
                "Exactly one outbox record should be saved");

        assertEquals("PENDING", outboxStatus,
                "New outbox record should initially be PENDING");
        assertEquals("ACCEPTED", eventStatus,
                "New event should initially be ACCEPTED");
    }

    @Test
    void missingEventShouldReturn404() throws Exception {

        mockMvc.perform(get(
                        "/api/v1/events/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("NOT_FOUND"));
    }

    @Test
    void failedPublishingShouldScheduleRetry() throws Exception {

        // 1. Create an event through the actual API.
        String requestBody = """
            {
              "eventType": "order.created",
              "payload": {
                "orderId": "ORD-RETRY-101"
              }
            }
            """;

        String response = mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String eventId = com.jayway.jsonpath.JsonPath.read(
                response, "$.eventId"
        );

        UUID eventUUID = UUID.fromString(eventId);

        // 2. Mock Kafka publisher to simulate publishing failure.
        OutboxPublisher publisher = Mockito.mock(OutboxPublisher.class);

        Mockito.doThrow(
                new IllegalStateException("Simulated Kafka failure")
        ).when(publisher).publish(any(EventOutbox.class));

        //added new comment
        //added another new comment
        // 3. Create worker using real database services.
        OutboxWorker worker = new OutboxWorker(
                claimService,
                completionService,
                publisher,
                10
        );

        // 4. Process the pending event.
        worker.processPendingEvents();

        // 5. Verify database state after failure.
        String outboxStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM event_outbox WHERE event_id = ?",
                String.class,
                eventUUID
        );

        Integer attempts = jdbcTemplate.queryForObject(
                "SELECT attempts FROM event_outbox WHERE event_id = ?",
                Integer.class,
                eventUUID
        );

        String lastError = jdbcTemplate.queryForObject(
                "SELECT last_error FROM event_outbox WHERE event_id = ?",
                String.class,
                eventUUID
        );

        Boolean retryScheduled = jdbcTemplate.queryForObject(
                """
                SELECT next_retry_at > CURRENT_TIMESTAMP
                FROM event_outbox
                WHERE event_id = ?
                """,
                Boolean.class,
                eventUUID
        );

        Boolean claimReleased = jdbcTemplate.queryForObject(
                """
                SELECT locked_at IS NULL AND claim_token IS NULL
                FROM event_outbox
                WHERE event_id = ?
                """,
                Boolean.class,
                eventUUID
        );

        assertEquals("PENDING", outboxStatus,
                "Failed event should return to PENDING");

        assertEquals(1, attempts,
                "Attempts should increment to 1");

        assertEquals("Simulated Kafka failure", lastError,
                "Last error should be recorded");

        assertEquals(Boolean.TRUE, retryScheduled,
                "Next retry time should be in the future");

        assertEquals(Boolean.TRUE, claimReleased,
                "Claim should be released after failure");
    }


    @Test
    void successfulPublishingShouldMarkEventAndOutboxAsPublished()
            throws Exception {

        String requestBody = """
        {
          "eventType": "order.created",
          "payload": {
            "orderId": "ORD-SUCCESS-101"
          }
        }
        """;

        String response = mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String eventId = com.jayway.jsonpath.JsonPath.read(
                response, "$.eventId"
        );

        UUID eventUUID = UUID.fromString(eventId);

        OutboxPublisher publisher = Mockito.mock(OutboxPublisher.class);

        OutboxWorker worker = new OutboxWorker(
                claimService,
                completionService,
                publisher,
                10
        );

        worker.processPendingEvents();

        String eventStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM webhook_events WHERE event_id = ?",
                String.class,
                eventUUID
        );

        String outboxStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM event_outbox WHERE event_id = ?",
                String.class,
                eventUUID
        );

        assertEquals("PUBLISHED", eventStatus);
        assertEquals("PUBLISHED", outboxStatus);

        Mockito.verify(publisher, Mockito.times(1))
                .publish(Mockito.any(EventOutbox.class));
    }



    @Test
    void fifthPublishingFailureShouldMarkEventAndOutboxAsFailed()
            throws Exception {

        // Ensure this test processes only its own event.
        jdbcTemplate.update("DELETE FROM event_outbox");
        jdbcTemplate.update("DELETE FROM webhook_events");

        String requestBody = """
        {
          "eventType": "order.created",
          "payload": {
            "orderId": "ORD-FAIL-101"
          }
        }
        """;

        String response = mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String eventId = com.jayway.jsonpath.JsonPath.read(
                response, "$.eventId"
        );

        UUID eventUUID = UUID.fromString(eventId);

        // Simulate Kafka publishing failure on every attempt.
        OutboxPublisher publisher = Mockito.mock(OutboxPublisher.class);

        Mockito.doThrow(
                new IllegalStateException("Simulated Kafka failure")
        ).when(publisher).publish(Mockito.any(EventOutbox.class));

        OutboxWorker worker = new OutboxWorker(
                claimService,
                completionService,
                publisher,
                1
        );

        // Execute five publishing attempts.
        for (int attempt = 1; attempt <= 5; attempt++) {

            worker.processPendingEvents();

            Integer actualAttempts = jdbcTemplate.queryForObject(
                    "SELECT attempts FROM event_outbox WHERE event_id = ?",
                    Integer.class,
                    eventUUID
            );

            assertEquals(
                    attempt,
                    actualAttempts,
                    "Attempt count should match the current attempt"
            );

            // Make the next retry immediately eligible.
            if (attempt < 5) {
                jdbcTemplate.update(
                        """
                        UPDATE event_outbox
                        SET next_retry_at = CURRENT_TIMESTAMP - INTERVAL '1 second'
                        WHERE event_id = ?
                        """,
                        eventUUID
                );
            }
        }

        String eventStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM webhook_events WHERE event_id = ?",
                String.class,
                eventUUID
        );

        String outboxStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM event_outbox WHERE event_id = ?",
                String.class,
                eventUUID
        );

        Integer finalAttempts = jdbcTemplate.queryForObject(
                "SELECT attempts FROM event_outbox WHERE event_id = ?",
                Integer.class,
                eventUUID
        );

        Boolean retryCleared = jdbcTemplate.queryForObject(
                "SELECT next_retry_at IS NULL FROM event_outbox WHERE event_id = ?",
                Boolean.class,
                eventUUID
        );

        assertEquals("FAILED", eventStatus);
        assertEquals("FAILED", outboxStatus);
        assertEquals(5, finalAttempts);
        assertEquals(Boolean.TRUE, retryCleared);

        Mockito.verify(publisher, Mockito.times(5))
                .publish(Mockito.any(EventOutbox.class));
    }



    @Test
    void replayShouldResetFailedEventAndOutbox() throws Exception {

        jdbcTemplate.update("DELETE FROM event_outbox");
        jdbcTemplate.update("DELETE FROM webhook_events");

        // 1. Create event.
        String requestBody = """
        {
          "eventType": "order.created",
          "payload": {
            "orderId": "ORD-REPLAY-101"
          }
        }
        """;

        String response = mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String eventId = com.jayway.jsonpath.JsonPath.read(
                response, "$.eventId"
        );

        UUID eventUUID = UUID.fromString(eventId);

        // 2. Simulate five publishing failures.
        OutboxPublisher publisher = Mockito.mock(OutboxPublisher.class);

        Mockito.doThrow(
                new IllegalStateException("Simulated Kafka failure")
        ).when(publisher).publish(Mockito.any(EventOutbox.class));

        OutboxWorker worker = new OutboxWorker(
                claimService,
                completionService,
                publisher,
                1
        );

        for (int attempt = 1; attempt <= 5; attempt++) {

            worker.processPendingEvents();

            if (attempt < 5) {
                jdbcTemplate.update(
                        """
                        UPDATE event_outbox
                        SET next_retry_at =
                            CURRENT_TIMESTAMP - INTERVAL '1 second'
                        WHERE event_id = ?
                        """,
                        eventUUID
                );
            }
        }

        // 3. Verify event has permanently failed.
        assertEquals(
                "FAILED",
                jdbcTemplate.queryForObject(
                        "SELECT status FROM webhook_events WHERE event_id = ?",
                        String.class,
                        eventUUID
                )
        );

        // 4. Replay through the actual API.
        mockMvc.perform(post("/api/v1/events/" + eventId + "/replay"))
                .andExpect(status().isOk());

        // 5. Verify event and outbox have been reset.
        String eventStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM webhook_events WHERE event_id = ?",
                String.class,
                eventUUID
        );

        String outboxStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM event_outbox WHERE event_id = ?",
                String.class,
                eventUUID
        );

        Integer attempts = jdbcTemplate.queryForObject(
                "SELECT attempts FROM event_outbox WHERE event_id = ?",
                Integer.class,
                eventUUID
        );

        assertEquals("ACCEPTED", eventStatus);
        assertEquals("PENDING", outboxStatus);
        assertEquals(0, attempts);

        Mockito.verify(publisher, Mockito.times(5))
                .publish(Mockito.any(EventOutbox.class));
    }






}

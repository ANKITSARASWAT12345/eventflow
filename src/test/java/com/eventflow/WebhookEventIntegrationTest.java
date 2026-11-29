
package com.eventflow;

import com.eventflow.outbox.*;
import org.junit.jupiter.api.BeforeEach;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import org.springframework.dao.DataAccessException;
import com.eventflow.event.persistence.WebhookEventRepository;
import com.eventflow.outbox.EventOutboxRepository;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;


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
    private OutboxClaimService concurrentClaimService;

    @MockitoSpyBean
    private EventOutboxRepository eventOutboxRepository;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.update("DELETE FROM event_outbox");
        jdbcTemplate.update("DELETE FROM webhook_events");
    }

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


    @Test
    void expiredClaimShouldBeRecoveredAndClaimTokenCleared() throws Exception {

        // 1. Create an event through the actual API.
        String requestBody = """
            {
              "eventType": "order.created",
              "payload": {
                "orderId": "ORD-RECOVERY-101"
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

        // 2. Claim the event.
        var claimedEvents = claimService.claimPendingEvents(1);

        assertEquals(1, claimedEvents.size());

        UUID oldClaimToken = claimedEvents.get(0).getClaimToken();
        assertNotNull(oldClaimToken);

        // 3. Simulate a worker crash by making the claim expired.
        jdbcTemplate.update(
                """
                UPDATE event_outbox
                SET locked_at = CURRENT_TIMESTAMP - INTERVAL '5 minutes'
                WHERE event_id = ?
                """,
                eventUUID
        );

        // 4. Recover expired claims.
        int recovered = claimService.recoverExpiredClaims();

        assertEquals(1, recovered);

        // 5. Verify database state.
        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM event_outbox WHERE event_id = ?",
                String.class,
                eventUUID
        );

        Boolean claimCleared = jdbcTemplate.queryForObject(
                """
                SELECT locked_at IS NULL AND claim_token IS NULL
                FROM event_outbox
                WHERE event_id = ?
                """,
                Boolean.class,
                eventUUID
        );

        assertEquals("PENDING", status);
        assertEquals(Boolean.TRUE, claimCleared);
    }

    @Test
    void staleClaimTokenShouldNotCompleteReclaimedEvent() throws Exception {

        // 1. Create an event through the API.
        String requestBody = """
            {
              "eventType": "order.created",
              "payload": {
                "orderId": "ORD-STALE-101"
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

        // 2. Worker A claims the event.
        var firstClaim = claimService.claimPendingEvents(1);

        assertEquals(1, firstClaim.size());

        UUID oldClaimToken = firstClaim.get(0).getClaimToken();

        // 3. Simulate Worker A crashing.
        jdbcTemplate.update(
                """
                UPDATE event_outbox
                SET locked_at = CURRENT_TIMESTAMP - INTERVAL '5 minutes'
                WHERE event_id = ?
                """,
                eventUUID
        );

        // 4. Recover the expired claim.
        assertEquals(1, claimService.recoverExpiredClaims());

        // 5. Worker B claims the recovered event.
        var secondClaim = claimService.claimPendingEvents(1);

        assertEquals(1, secondClaim.size());

        UUID newClaimToken = secondClaim.get(0).getClaimToken();

        assertNotNull(newClaimToken);
        assertNotEquals(oldClaimToken, newClaimToken);

        // 6. Worker A tries completing the event using its stale token.
        boolean completed = completionService.markPublished(
                eventUUID,
                oldClaimToken
        );

        assertFalse(completed);

        // 7. Verify Worker B still owns the event.
        String outboxStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM event_outbox WHERE event_id = ?",
                String.class,
                eventUUID
        );

        String eventStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM webhook_events WHERE event_id = ?",
                String.class,
                eventUUID
        );

        assertEquals("PROCESSING", outboxStatus);
        assertEquals("ACCEPTED", eventStatus);
    }

    @Test
    void listEventsShouldSupportPaginationAndOptionalFilters() throws Exception {
        mockMvc.perform(get("/api/v1/events")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0));

        String requestBody = """
                {
                  "eventType": "order.created",
                  "payload": {"orderId": "ORD-LIST-101"}
                }
                """;

        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/events")
                        .param("eventType", "order"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].eventType")
                        .value("order.created"));
    }


    @Test
    void activeClaimShouldNotBeRecovered() throws Exception {

        // 1. Create an event.
        String requestBody = """
            {
              "eventType": "order.created",
              "payload": {
                "orderId": "ORD-ACTIVE-101"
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

        // 2. Claim the event.
        var claimedEvents = claimService.claimPendingEvents(1);

        assertEquals(1, claimedEvents.size());

        UUID claimToken = claimedEvents.get(0).getClaimToken();
        assertNotNull(claimToken);

        // 3. Attempt recovery while the lease is still active.
        int recovered = claimService.recoverExpiredClaims();

        assertEquals(0, recovered);

        // 4. Verify the claim remains untouched.
        String status = jdbcTemplate.queryForObject(
                "SELECT status FROM event_outbox WHERE event_id = ?",
                String.class,
                eventUUID
        );

        Boolean claimPreserved = jdbcTemplate.queryForObject(
                """
                SELECT locked_at IS NOT NULL AND claim_token = ?
                FROM event_outbox
                WHERE event_id = ?
                """,
                Boolean.class,
                claimToken,
                eventUUID
        );

        assertEquals("PROCESSING", status);
        assertEquals(Boolean.TRUE, claimPreserved);
    }

    @Test
    void shouldReturnBadRequestWhenPayloadIsNotObject() throws Exception {

        String requestBody = """
            {
              "eventType": "order.created",
              "payload": "invalid-payload"
            }
            """;

        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message")
                        .value("Event payload must be a JSON object"));
    }


    @Test
    void eventShouldRollbackWhenOutboxCreationFails() throws Exception {

        doThrow(new RuntimeException("Simulated outbox failure"))
                .when(eventOutboxRepository)
                .save(any(EventOutbox.class));

        String requestBody = """
            {
              "eventType": "order.created",
              "payload": {
                "orderId": "ORD-ROLLBACK-101"
              }
            }
            """;

        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isInternalServerError());

        Integer eventCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM webhook_events",
                Integer.class
        );

        Integer outboxCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM event_outbox",
                Integer.class
        );

        assertEquals(0, eventCount);
        assertEquals(0, outboxCount);

        reset(eventOutboxRepository);
    }


    @Test
    void concurrentWorkersShouldClaimDifferentEvents() throws Exception {

        String firstRequest = """
            {
              "eventType": "order.created",
              "payload": {"orderId": "ORD-CONCURRENT-101"}
            }
            """;

        String secondRequest = """
            {
              "eventType": "order.created",
              "payload": {"orderId": "ORD-CONCURRENT-102"}
            }
            """;

        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(firstRequest))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondRequest))
                .andExpect(status().isCreated());

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch startSignal = new CountDownLatch(1);

        try {
            Future<List<EventOutbox>> firstWorker = executor.submit(() -> {
                startSignal.await();
                return concurrentClaimService.claimPendingEvents(1);
            });

            Future<List<EventOutbox>> secondWorker = executor.submit(() -> {
                startSignal.await();
                return concurrentClaimService.claimPendingEvents(1);
            });

            startSignal.countDown();

            List<EventOutbox> firstClaims =
                    firstWorker.get(10, TimeUnit.SECONDS);

            List<EventOutbox> secondClaims =
                    secondWorker.get(10, TimeUnit.SECONDS);

            Set<UUID> claimedEventIds = new HashSet<>();

            firstClaims.forEach(outbox ->
                    claimedEventIds.add(outbox.getEventId()));

            secondClaims.forEach(outbox ->
                    claimedEventIds.add(outbox.getEventId()));

            assertEquals(2, firstClaims.size() + secondClaims.size());
            assertEquals(2, claimedEventIds.size());

        } finally {
            executor.shutdownNow();
        }
    }



}

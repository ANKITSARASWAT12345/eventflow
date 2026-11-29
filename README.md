# EventFlow — Reliable Webhook Event Infrastructure

**EventFlow** is a Java-based webhook event infrastructure project designed to explore reliable event ingestion, transactional messaging, asynchronous processing, retry handling, and failure recovery.

It uses PostgreSQL, the transactional outbox pattern, and Apache Kafka to ensure that accepted events are persisted before asynchronous publication.

The project is being developed with a focus on production-oriented backend engineering, distributed systems, reliability, automated testing, and containerized deployment.

## Current Project Status

**Core event ingestion and asynchronous Kafka publishing are implemented and integration-tested.**

The current implementation includes:

- REST APIs for event creation and retrieval.
- Atomic persistence of events and outbox records.
- Asynchronous Kafka publishing through an outbox worker.
- Configurable retry policies and failure tracking.
- Outbox claim management and expired-claim recovery.
- Manual replay of failed events.
- Docker-based application and infrastructure setup.

Outbound HTTP webhook delivery, destination management, authentication, and production deployment are planned for future phases.

## Architecture

```text
                  API Client
                      |
                      v
              Spring Boot REST API
                      |
                      v
                Event Service
                      |
              Single DB Transaction
                      |
              +-------+-------+
              |               |
              v               v
         Webhook Event    Event Outbox
              |               |
              +-------+-------+
                      |
                      v
                PostgreSQL
                      |
                      v
              Outbox Worker
                      |
                Retry Policy
                      |
                      v
                 Apache Kafka
                      |
                      v
              Future Delivery Workers
                      |
                      v
           Registered Webhook Endpoints
```

### Event Processing Flow

1. A client submits an event through the REST API.
2. The application validates the event type and JSON payload.
3. The event and corresponding outbox record are persisted in the same database transaction.
4. The outbox worker claims eligible records from PostgreSQL.
5. Claimed events are published to Kafka.
6. The outbox record is updated to reflect successful publication or a failed attempt.
7. Failed publishing attempts are scheduled for retry according to the configured retry policy.
8. Failed events can be manually replayed through the API.

The transactional outbox pattern prevents the application from committing an event without also persisting the corresponding publication record.

## Technology Stack

| Component | Technology |
|---|---|
| Language | Java 21 |
| Backend framework | Spring Boot 4.1.2 |
| Build tool | Maven |
| Database | PostgreSQL 16 |
| Database migrations | Flyway |
| ORM | Spring Data JPA / Hibernate |
| Messaging | Apache Kafka 4.3.1 |
| API documentation | Springdoc OpenAPI |
| Containerization | Docker, Docker Compose |
| Health and metrics | Spring Boot Actuator, Micrometer |
| Testing | JUnit 5, Spring Boot Test, Testcontainers |
| Database testing | PostgreSQL Testcontainers |

## Implemented Features

### 1. Event Ingestion API

`POST /api/v1/events`

Accepts and validates incoming events.

Example request:

```json
{
  "eventType": "order.created",
  "payload": {
    "orderId": "ORD-1001",
    "amount": 1499,
    "currency": "INR"
  }
}
```

- Validates event type and payload.
- Requires the payload to be a JSON object.
- Persists the event and outbox record atomically.
- Returns HTTP `201 Created` on successful creation.

### 2. Event Retrieval API

`GET /api/v1/events/{eventId}`

Retrieves a previously created event using its unique identifier.

Returns HTTP `404 Not Found` when the event does not exist.

### 3. Transactional Outbox

- Stores event publication records in PostgreSQL.
- Uses a single transaction for event and outbox persistence.
- Uses JSONB for event payload storage.
- Tracks publication status, attempts, timestamps, and errors.
- Uses database constraints and indexes for data integrity and efficient claiming.

### 4. Asynchronous Kafka Publishing

- Publishes events asynchronously through a background outbox worker.
- Uses Kafka event identifiers as message keys.
- Supports configurable batch size and polling interval.
- Separates event ingestion from message publication.

### 5. Retry and Failure Handling

- Configurable maximum publishing attempts.
- Exponential retry delay.
- Failed publication tracking.
- Failed events transition to a terminal failure state after retry exhaustion.
- Manual replay support for failed events.

### 6. Outbox Claim Management

- Uses PostgreSQL `FOR UPDATE SKIP LOCKED` for concurrent claiming.
- Supports claim leases and expired-claim recovery.
- Uses claim tokens to prevent stale workers from updating records after a claim has been reclaimed.

### 7. Integration Testing

Integration tests use PostgreSQL Testcontainers and cover important event lifecycle scenarios, including:

- Event and outbox persistence.
- Transaction rollback.
- Successful Kafka publication flow (with a controlled publisher in tests).
- Publishing failures and retry exhaustion.
- Manual replay.
- Expired claim recovery.
- Stale claim token protection.
- Concurrent worker claiming.
- API validation and error responses.

**Latest verified test suite:** 19 tests passed, 0 failures, 0 errors.

## API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/events` | Create an event |
| GET | `/api/v1/events/{eventId}` | Retrieve an event |
| POST | `/api/v1/events/{eventId}/replay` | Replay a failed event |
| GET | `/actuator/health` | Application health |

Swagger UI:

`http://localhost:8080/swagger-ui.html`

## Local Development

### Prerequisites

- Java 21
- Docker Desktop
- Git
- Maven Wrapper included in the repository

### 1. Clone the repository

```powershell
git clone https://github.com/ANKITSARASWAT12345/eventflow.git
cd eventflow
```

### 2. Configure environment variables

Create a `.env` file in the project root:

```env
POSTGRES_PASSWORD=your_local_development_password
```

Use your own development password. Do not commit `.env` or real credentials.

### 3. Build the application image

```powershell
docker build -t eventflow-api:latest .
```

### 4. Start the complete stack

```powershell
docker compose up -d
```

### 5. Verify services

```powershell
docker compose ps
```

Check application health:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

Expected status:

```json
{
  "status": "UP"
}
```

### 6. View application logs

```powershell
docker compose logs eventflow-api --tail 100
```

### 7. Run tests

```powershell
.\mvnw.cmd clean test
```

## Configuration

Important configuration properties can be adjusted through `application.yml` and environment variables.

| Variable | Purpose |
|---|---|
| `DB_URL` | PostgreSQL JDBC connection URL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka bootstrap server |
| `POSTGRES_PASSWORD` | PostgreSQL Docker initialization password |

Outbox worker settings, retry limits, retry delay, and batch size are configurable through application properties.

## Engineering Principles

- Atomic database transactions.
- Reliable asynchronous event processing.
- Database-backed message publication.
- Explicit retry and failure states.
- Concurrent processing with database-level locking.
- Version-controlled schema migrations.
- Automated integration testing.
- Containerized development environment.
- Secure handling of configuration and secrets.

## Roadmap

### Completed

- [x] Spring Boot project setup
- [x] Event creation and retrieval APIs
- [x] PostgreSQL persistence
- [x] Flyway migrations
- [x] Transactional outbox implementation
- [x] Kafka publishing worker
- [x] Configurable retry policy
- [x] Claim lease and recovery handling
- [x] Failed event replay
- [x] API validation and exception handling
- [x] Integration and concurrency tests
- [x] Dockerfile and Docker Compose setup

### Planned

- [ ] Webhook destination and subscription management
- [ ] Outbound HTTP delivery workers
- [ ] HMAC-based webhook signature verification
- [ ] Delivery attempts and history
- [ ] Delivery-level retry and dead-letter handling
- [ ] Tenant isolation and API authentication
- [ ] Rate limiting and destination-level controls
- [ ] Prometheus and Grafana dashboards
- [ ] CI/CD with GitHub Actions
- [ ] Kubernetes deployment
- [ ] AWS deployment
- [ ] Load testing and performance benchmarks

## License

License to be selected before public release.

## Author

Developed as a backend engineering portfolio project to explore reliable event processing, Java backend development, distributed systems, and production-oriented infrastructure.
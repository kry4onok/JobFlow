# JobFlow

Production-style backend for durable background job processing.

JobFlow exposes a REST API for submitting jobs, stores them in PostgreSQL, processes due jobs with a scheduled worker, retries failures with exponential backoff, and moves exhausted jobs to a dead-letter state.

## Why This Project Exists

This project is meant to demonstrate backend reliability patterns that are common in production systems:

- durable queue backed by PostgreSQL;
- atomic worker polling with `FOR UPDATE SKIP LOCKED`;
- idempotent job submission;
- retry scheduling with exponential backoff;
- dead-letter workflow;
- worker lock recovery;
- OpenAPI documentation;
- Actuator and Prometheus metrics;
- Docker Compose local environment;
- unit and integration tests with Testcontainers.

## Tech Stack

- Java 21
- Spring Boot 3
- Spring Web, JDBC, Validation, Actuator
- PostgreSQL 16
- Flyway migrations
- Micrometer and Prometheus
- Gradle
- Docker Compose
- JUnit 5, Testcontainers

## Architecture

```mermaid
flowchart LR
    Client["API client"] --> Controller["JobController"]
    Controller --> Service["JobService"]
    Service --> Repo["JdbcJobRepository"]
    Repo --> Postgres[("PostgreSQL jobs table")]

    Worker["JobProcessor"] --> Repo
    Worker --> Registry["JobHandlerRegistry"]
    Registry --> Email["EMAIL handler"]
    Registry --> Webhook["WEBHOOK handler"]
    Registry --> Report["REPORT handler"]

    Worker --> Metrics["Micrometer metrics"]
    Metrics --> Prometheus["Prometheus"]
```

## Job Lifecycle

```mermaid
stateDiagram-v2
    [*] --> QUEUED
    QUEUED --> RUNNING
    RUNNING --> COMPLETED
    RUNNING --> RETRY_SCHEDULED
    RUNNING --> DEAD_LETTER
    RETRY_SCHEDULED --> RUNNING
    DEAD_LETTER --> QUEUED: retry
    QUEUED --> CANCELLED
    RETRY_SCHEDULED --> CANCELLED
```

## Local Run

Start PostgreSQL, the API, and Prometheus:

```bash
docker compose -f docker/docker-compose.yml up --build
```

Services:

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui`
- Actuator health: `http://localhost:8080/actuator/health`
- Prometheus metrics: `http://localhost:8080/actuator/prometheus`
- Prometheus UI: `http://localhost:9090`

Run the API directly against local PostgreSQL:

```bash
docker compose -f docker/docker-compose.yml up -d postgres
./gradlew bootRun
```

## API Examples

Submit an email job:

```bash
curl -s -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "EMAIL",
    "priority": "HIGH",
    "idempotencyKey": "welcome-email-user-42",
    "maxAttempts": 3,
    "payload": {
      "to": "user@example.com",
      "subject": "Welcome"
    }
  }' | jq
```

Submit a job that will fail and be retried:

```bash
curl -s -X POST http://localhost:8080/api/jobs \
  -H "Content-Type: application/json" \
  -d '{
    "type": "WEBHOOK",
    "priority": "NORMAL",
    "maxAttempts": 2,
    "payload": {
      "url": "https://example.com/hook",
      "simulateFailure": true
    }
  }' | jq
```

List failed jobs:

```bash
curl -s "http://localhost:8080/api/jobs?status=DEAD_LETTER&limit=20" | jq
```

Retry a dead-letter job:

```bash
curl -s -X PATCH http://localhost:8080/api/jobs/{jobId}/retry | jq
```

View queue stats:

```bash
curl -s http://localhost:8080/api/jobs/stats | jq
```

## Configuration

Defaults can be overridden through environment variables:

| Variable | Default |
| --- | --- |
| `DB_HOST` | `localhost` |
| `DB_PORT` | `5432` |
| `DB_NAME` | `jobflow` |
| `DB_USER` | `jobflow` |
| `DB_PASSWORD` | `jobflow` |
| `WORKER_ENABLED` | `true` |
| `WORKER_BATCH_SIZE` | `5` |
| `WORKER_POLL_DELAY` | `PT2S` |
| `WORKER_LOCK_DURATION` | `PT45S` |
| `RETRY_BASE_DELAY` | `PT10S` |
| `RETRY_MAX_DELAY` | `PT10M` |

## Tests

Run unit tests:

```bash
./gradlew test
```

Run integration tests:

```bash
./gradlew integrationTest
```

Integration tests require Docker because they use PostgreSQL through Testcontainers.

## API Surface

- `POST /api/jobs` - submit a job.
- `GET /api/jobs` - list jobs with optional `status`, `type`, and `limit`.
- `GET /api/jobs/{jobId}` - get one job.
- `PATCH /api/jobs/{jobId}/cancel` - cancel a queued or retry-scheduled job.
- `PATCH /api/jobs/{jobId}/retry` - retry a dead-letter job.
- `GET /api/jobs/stats` - count jobs by status.

## Portfolio Notes

The interesting part of the project is not the number of endpoints. The project focuses on concurrency, retries, idempotency, transactional polling, and operational visibility, which are the parts of backend work that usually matter once a system is running in production.

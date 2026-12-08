# Time Deposit Service

## Purpose & Tech Stack

REST service for time deposits (savings) built around the existing production interest calculator.
It exposes exactly two endpoints: retrieving all time deposits and applying one month of interest to all of them as of a given date (today by default).
The calculator's behaviour is preserved bit-for-bit and proven by characterization tests with literal expected values.
Balances, dates and withdrawals are persisted in PostgreSQL; the API is documented with OpenAPI, protected by HTTP Basic, and observable through JSON logs with a request correlation ID, Prometheus metrics and a provisioned Grafana dashboard.

| Area | Choice |
| --- | --- |
| Runtime | Java 17 |
| Framework | Spring Boot 3.5 (Web MVC, jOOQ, Security, Actuator) |
| Persistence | PostgreSQL 16, Liquibase migrations |
| API docs | springdoc-openapi / Swagger UI |
| Observability | Micrometer, Prometheus, Grafana, JSON logs (logstash encoder), `X-Request-Id` |
| Testing | JUnit 5, Mockito, AssertJ, MockMvc slice tests, H2 repository tests, Testcontainers PostgreSQL IT |
| Load testing | Gatling, optional `perf` module (`-Pperf`) |
| Build | Maven multi-module: `api`, `db`, `impl`, `perf` |

## Getting Started

### Option 1: Docker Compose

Prerequisites: Docker and Docker Compose.

```bash
docker compose up -d --build
```

Wait until the service is ready:

```bash
curl -s http://localhost:8080/actuator/health/readiness
```

Database credentials can be overridden with `DATABASE_URL`, `DATABASE_USERNAME` and `DATABASE_PASSWORD` environment variables.

### Option 2: Local run

Prerequisites:
- JDK 17+ and the Maven wrapper (no Maven installation needed).
- **Database:** either activate the `demo` profile (in-memory H2, no external DB needed) **or** have PostgreSQL 16 running locally before starting the app. Without `demo`, the app connects to `jdbc:postgresql://localhost:5432/time_deposit` (`time_deposit` / `time_deposit`) on startup and will fail if PostgreSQL is not running.

**A. No external database (`demo` profile — H2 in-memory + seed data):**

```bash
./mvnw -pl impl -am package -DskipTests
java -jar impl/target/time-deposit-impl-1.0.0-SNAPSHOT.jar --spring.profiles.active=demo
```

Or run directly via Maven / IDE (set active profile to `demo` in your IDE run configuration):

```bash
./mvnw -pl impl spring-boot:run -Dspring-boot.run.profiles=demo
```

**B. With local PostgreSQL (default profile):**

Ensure PostgreSQL is running on `localhost:5432` with database `time_deposit` and user/password `time_deposit` / `time_deposit` (for example, `docker compose up -d db`, or override `DATABASE_URL`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`), then run:

```bash
./mvnw -pl impl -am package -DskipTests
java -jar impl/target/time-deposit-impl-1.0.0-SNAPSHOT.jar
```

On Windows use `.\mvnw.cmd` instead of `./mvnw`. By default, PostgreSQL runs only the `schema` Liquibase context; pass `--spring.liquibase.contexts=schema,demo` if you also want demo seed data.

### Triggering Endpoints via Swagger UI

Once the service is running:

1. Open http://localhost:8080/swagger-ui.html (the OpenAPI JSON contract is at http://localhost:8080/v3/api-docs).
2. Click **Authorize** and enter HTTP Basic credentials (`basicAuth`):
   - `viewer` / `viewer` (`VIEWER` role) — can call `GET /api/time-deposits` only (`POST` returns `403`).
   - `operator` / `operator` (`VIEWER` + `OPERATOR` roles) — can call both endpoints.
   Click **Authorize**, then **Close**.
3. Under **Time Deposits**, expand an endpoint and click **Try it out**:
   - `GET /api/time-deposits` — click **Execute** to retrieve all time deposits.
   - `POST /api/time-deposits/update-balances` — optionally enter `date` (`YYYY-MM-DD`, e.g. `2026-12-07`; defaults to today if omitted) and click **Execute** to apply one month of interest.

## Service Endpoints & URLs

| Service | URL | Credentials |
| --- | --- | --- |
| REST API (read) | `GET http://localhost:8080/api/time-deposits` | `viewer` / `viewer` |
| REST API (update) | `POST http://localhost:8080/api/time-deposits/update-balances?date=2026-12-07` | `operator` / `operator` |
| Swagger UI | http://localhost:8080/swagger-ui.html | public; use **Authorize** with `viewer` / `viewer` or `operator` / `operator` |
| OpenAPI JSON | http://localhost:8080/v3/api-docs | - |
| Liveness / readiness | http://localhost:8080/actuator/health/liveness, http://localhost:8080/actuator/health/readiness | public |
| Prometheus metrics | http://localhost:8080/actuator/prometheus | `operator` / `operator` |
| Prometheus UI | http://localhost:9090 | - |
| Grafana | http://localhost:3000 (dashboard `/d/time-deposit-overview`) | `admin` / `admin` |
| PostgreSQL | `localhost:5432`, database `time_deposit` | `time_deposit` / `time_deposit` |

## Testing & Load Testing

```bash
# Unit, slice and repository tests (H2) - no Docker needed
./mvnw test

# Fast subset by naming pattern
./mvnw test -Dtest="*Test" "-Dsurefire.failIfNoSpecifiedTests=false"

# Everything, including Testcontainers integration tests (skipped without Docker) and JaCoCo report
./mvnw verify
```

The JaCoCo report is written to `impl/target/site/jacoco/index.html`.

Load tests run against a started stack:

```bash
./mvnw -pl perf -Pperf gatling:test
./mvnw -pl perf -Pperf gatling:test "-Dperf.simulation=org.ikigaidigital.perf.HighContentionUpdateSimulation"
```

Target URL and credentials are parameterized by system properties: `baseUrl`, `viewerUser`, `viewerPassword`, `operatorUser`, `operatorPassword`.
Pick the simulation with `-Dperf.simulation=...` (default: `org.ikigaidigital.perf.MixedTrafficSimulation`). HTML reports are written to `perf/target/gatling/`.

## Architecture Highlights & API Examples

- Hexagonal layout: the HTTP contract lives in `api`, migrations in `db`, and the application, services, persistence adapters, calculation utilities and tests in `impl`.
- `TimeDepositCalculator` is the untouched production logic, hidden behind the `InterestCalculator` port so future calculation strategies can be added without changing callers.
- Each layer owns its Lombok DTOs: HTTP DTOs in `api`, service commands/results in `impl/dto/service`, persistence DTOs in `impl/dto/repository`.
- Balance updates run in one transaction: deposits are locked with `SELECT ... FOR UPDATE`, the calculator mutates domain objects, and the new balances plus `lastInterestAppliedDate` are persisted. Concurrent updates therefore compound instead of overwriting each other.
- Every request gets an `X-Request-Id` (accepted or generated), propagated to logs via MDC.

Read deposits:

```bash
curl -s -u viewer:viewer http://localhost:8080/api/time-deposits
```

```json
{
  "timeDeposits": [
    {
      "id": 1,
      "planType": "basic",
      "balance": 10000.00,
      "openedDate": "2026-10-01",
      "lastInterestAppliedDate": null,
      "withdrawals": [
        { "id": 1, "amount": 250.00, "date": "2026-11-15" }
      ]
    }
  ]
}
```

Apply interest (date is optional, defaults to today):

```bash
curl -s -u operator:operator -X POST "http://localhost:8080/api/time-deposits/update-balances?date=2026-12-07"
```

```json
{
  "asOfDate": "2026-12-07",
  "timeDeposits": [
    { "id": 1, "planType": "basic", "balance": 10008.33, "lastInterestAppliedDate": "2026-12-07" }
  ]
}
```

Error payload (same shape for `400`, `401`, `403`, `404`, `405`, `406`, `415` and `500`):

```json
{
  "code": "UNAUTHORIZED",
  "detail": "Authentication is required",
  "requestId": "3f1c2a9e-8f7d-4b2a-9c1e-2d3f4a5b6c7d",
  "timestamp": "2026-12-07T10:00:00Z"
}
```

See [ASSUMPTIONS.md](ASSUMPTIONS.md) for decisions where the brief was deliberately open, and [AI_USAGE.md](AI_USAGE.md) for the AI-assisted development record.

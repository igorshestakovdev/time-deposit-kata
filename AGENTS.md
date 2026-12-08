# Java service project rules

[Project layout](#project-layout) · [Layer-specific DTOs](#layer-specific-dtos) · [Code style](#code-style) · [Blank lines and indentation](#blank-lines-and-indentation) · [SQL migrations](#sql-migrations) · [OpenAPI, security and observability](#openapi-security-and-observability) · [Testing and load testing](#testing-and-load-testing) · [README structure](#readme-structure) · [Verification and handoff](#verification-and-handoff) · [Project specifics](#project-specifics)

## Project layout

Start with one Maven build and three modules. `api` owns HTTP contracts and public DTOs. `db` owns schema migrations. `impl` contains the runnable application, its logic and tests. Dependencies flow from `impl` to `api` and `db`.

Example paths below omit the Java source root and base package.

```text
api/
  controller/PaymentApi.java
  dto/payment/create/CreatePaymentRequest.java
  dto/payment/create/CreatePaymentResponse.java
db/
  src/main/resources/db/changelog/001_create_payment.sql
impl/
  config/props/PaymentProperties.java
  dto/service/payment/create/CreatePaymentCommand.java
  dto/service/payment/create/CreatePaymentResult.java
  dto/repository/payment/create/PaymentInsertData.java
  dto/repository/payment/create/StoredPaymentData.java
  exception/GlobalExceptionHandler.java
  controller/impl/PaymentControllerImpl.java
  service/PaymentService.java
  service/impl/PaymentServiceImpl.java
  repository/PaymentRepository.java
  repository/impl/PaymentRepositoryImpl.java
  utils/
```

- Keep interfaces at the root of `service` and `repository` in `impl`, and keep the HTTP interface in `api`. Place concrete classes in the corresponding `impl` subpackage (`controller/impl`, `service/impl`, `repository/impl`). A single implementation takes the interface name (or `Api` contract stem + `ControllerImpl`) plus `Impl`, with that exact capitalization.
- Declare routes, parameters, validation and response types once in the API contract. In the example, `PaymentControllerImpl implements PaymentApi` directly without a redundant marker interface in `impl`. Group request, response and supporting DTOs by feature and operation. Keep JPA entities in a dedicated `entity` package in `impl` (or persistence-generated records inside `repository/impl` when using jOOQ).
- A controller delegates the use case. A service owns business decisions and transaction boundaries. A repository owns queries and row mapping. Add a package such as `integration` when the application has an external dependency to isolate.
- Keep all application-owned configuration properties classes in the `config/props` package of `impl`. Group related settings under one `@ConfigurationProperties` prefix and inject the typed properties object where needed.
- Centralize HTTP exception handling in `GlobalExceptionHandler` using `@RestControllerAdvice`. Let controllers propagate exceptions. Map domain and validation failures to HTTP statuses and a common error response in one place. Return a generic message for unexpected failures and log the cause server-side.
- Add an optional `perf` Maven module activated via `-Pperf` for Gatling load tests so performance-test dependencies stay out of the main build.
- Keep containerization and local observability assets (`prometheus`, `grafana` provisioning/dashboards, and lightweight HTTP stubs for external dependencies) under `docker/`, wired with `Dockerfile` and `docker-compose.yml`.

### Layer-specific DTOs

Each layer declares its own input and output DTOs, even when the fields match. Each interface uses the types owned by its layer.

| Layer | Example package | Example input and output |
| --- | --- | --- |
| Controller | `api` module, `dto/payment/create` | `CreatePaymentRequest`, `CreatePaymentResponse` |
| Service | `impl` module, `dto/service/payment/create` | `CreatePaymentCommand`, `CreatePaymentResult` |
| Repository | `impl` module, `dto/repository/payment/create` | `PaymentInsertData`, `StoredPaymentData` |

The controller maps the HTTP request to the service command and the service result to the HTTP response. The service maps its command to the repository input and the repository output to its own result. The repository maps database rows to its output DTO. Keep simple conversions in the calling class and extract a mapper when several callers share a conversion.

## Code style

- **KISS comes first.** Keep a short calculation, validation or mapping in the class that owns it. A private method is usually enough. Extract a class when you can name its distinct responsibility or point to callers that need the same rule.
- **SOLID and DRY.** Give each class one reason to change. Keep interfaces small, use constructor injection and prefer composition for shared behavior. Keep one authoritative implementation of each business rule. Similar-looking code can evolve independently when it represents different rules.
- **Keep classes small.** Aim for at most 150 lines of handwritten production code per class, excluding imports, comments and blank lines. Use this as a review threshold. Keep a cohesive class together when splitting it would make the flow harder to follow.
- **Use top-level types.** Put each authored class and DTO in its own file. Do not write nested static classes, including in tests. Use a top-level fixture when a test needs a helper type.
- **Use Lombok for boilerplate.** Prefer `final` dependencies and `@RequiredArgsConstructor` for injection. Use focused annotations such as `@Getter` and `@Slf4j` where needed. Omit handwritten empty constructors. Use `@NoArgsConstructor` only when a framework requires it. Choose `equals`, `hashCode` and logged fields deliberately.
- Introduce a pattern for a concrete need. Repository isolates persistence. Adapter isolates an external contract. Add delivery patterns such as Transactional Outbox when the use case requires durable delivery after commit.

### Blank lines and indentation

Apply these rules to all handwritten Java code, including tests.

- **Methods.** Leave exactly one empty line immediately after the opening brace of every nonempty method, even a method with a single statement.
- **Loops.** Use braces for `for`, enhanced `for`, `while` and `do` loops. Leave one empty line after the opening brace and indent the body one level.
- **Logical steps.** Separate distinct steps such as validation, preparation, iteration and returning the result with one empty line. Keep statements that perform the same step together. Leave empty lines free of spaces and tabs.

```java
BigDecimal totalAmount(List<Payment> payments) {

    BigDecimal total = BigDecimal.ZERO;

    for (Payment payment : payments) {

        total = total.add(payment.getAmount());
    }

    return total;
}
```

## SQL migrations

Write schema changes and data migrations as versioned **SQL files** in `db`. With Liquibase, use formatted SQL changesets. Keep applied migrations immutable and add a new changeset for corrections. Model relationships with keys and constraints. Add indexes for actual lookup paths. Run the same migrations in integration tests. When using jOOQ, regenerate its types from the migrated schema.

- Separate schema migrations (`context:schema`) from local/demo seed data (`context:demo` or profile-gated seeds) in the master changelog.
- Tag database-specific DDL (such as PostgreSQL `btree_gist` or `EXCLUDE USING gist`) with `dbms:postgresql` so H2-backed jOOQ code generation skips it cleanly.
- Keep jOOQ-generated classes strictly inside `repository/impl` and map them to repository DTOs before returning to services.

## OpenAPI, security and observability

- **Swagger / OpenAPI (`springdoc-openapi`).** Document routes, parameters, status codes and schemas directly on the `api` module interfaces (`@Tag`, `@Operation`, `@ApiResponses`, `@Parameter`) and DTOs (`@Schema`). Reference the shared `ApiErrorResponse` schema for error responses. Configure OpenAPI metadata and security schemes in `impl` (`config/OpenApiConfig`) and expose `/swagger-ui.html` and `/v3/api-docs`.
- **Security and unified errors.** Define role-based access control in `impl` (`config/SecurityConfig`). Format `401` and `403` responses with the same `ApiErrorResponse` payload (`code`, `detail`, `requestId`, `timestamp`) used by `GlobalExceptionHandler`.
- **Probes, metrics and structured logs.** Expose `/actuator/health/liveness` and `/actuator/health/readiness` publicly; protect `/actuator/prometheus` and detailed `/actuator/health/**`. Use structured JSON logging (e.g., `logstash-logback-encoder` via `logback-spring.xml`) with a servlet filter propagating `X-Request-Id` and key entity IDs via SLF4J MDC.
- **Local stack (`docker-compose.yml`).** Provide a one-command `docker compose up -d --build` stack with the database, lightweight stubs for external HTTP/SMTP dependencies (e.g., Python stubs, Mailpit), Prometheus, and pre-provisioned Grafana dashboards.

## Testing and load testing

- **Unit and slice tests (`*Test`).** Mirror production packages in `impl/src/test/`. Use fast unit tests for business rules and `@WebMvcTest` slice tests for controller contracts, validation and error mapping.
- **Integration tests (`*IT`).** Run repository, Liquibase and end-to-end tests against the target database engine (e.g., Embedded PostgreSQL or Testcontainers) and in-process stubs (e.g., GreenMail, WireMock) so `./mvnw test` passes without external Docker services. Cover concurrency races, idempotency and failure recovery when applicable, and generate JaCoCo coverage reports.
- **Gatling load tests (`perf` module).** Place Gatling simulations in `perf` under `-Pperf` (`./mvnw -pl perf -Pperf gatling:test`). Parameterize target URL and credentials via system properties, and include simulations for high-contention races and mixed/idempotent traffic against a running stack.

## README structure

Keep `README.md` concise, scannable and copy-paste friendly with these sections:

1. **Purpose & Tech Stack:** One-paragraph summary of what the service does and its core guarantees, followed by a compact tech stack table.
2. **Getting Started:** Option 1 (`docker compose up -d --build` with optional env overrides and readiness check) and Option 2 (local run prerequisites, `demo` profile, and `./mvnw` / `.\mvnw.cmd` commands).
3. **Service Endpoints & URLs:** A table listing the REST API, Swagger UI, Grafana (and dashboard link), Prometheus, mail/stub UIs, Actuator probes and database, with demo credentials.
4. **Testing & Load Testing:** Copyable commands for the full suite (`./mvnw test`), fast unit/slice tests (`-Dtest="*Test"`), integration tests, JaCoCo report location, and Gatling simulations (`-pl perf -Pperf gatling:test`).
5. **Architecture Highlights & API Examples:** Brief bullets on key invariants plus copyable `curl` requests and sample JSON responses for core and operational endpoints.

## Verification and handoff

- Mirror production packages in tests. Use focused unit tests for business rules, HTTP tests for controller contracts and repository tests against the target database engine. Cover concurrency and failure recovery when the operation depends on them.
- Give a runnable service health checks, structured logs with a correlation ID, and metrics for important operations and failures. Keep credentials and personal data out of logs. Keep unbounded identifiers out of metric labels.
- Keep `README.md` short. Include purpose, prerequisites, copyable startup and test commands, required configuration and one working request. Verify the instructions from a clean checkout.
- Keep this `AGENTS.md` and its contents links current as the project evolves. Add project-specific invariants and the actual migration, generation and verification commands. Link to the README for startup. For a recurring multi-step procedure, add and link `.agents/skills/<name>/SKILL.md` with its trigger, steps and verification.

## Project specifics

For startup instructions, prerequisites, endpoints, and demo credentials, see [README.md](README.md).

### Modules and packages

| Module | Responsibility |
| --- | --- |
| `api` | HTTP contract (`TimeDepositApi`), public Lombok DTOs, `ApiErrorResponse`, OpenAPI annotations |
| `db` | Liquibase formatted SQL changesets and the master changelog |
| `impl` | Runnable Spring Boot app: `config`, `controller/impl`, `dto` (`service`, `repository`), `exception`, `repository` (`impl`, with generated jOOQ types in `repository/impl/jooq`), `service` (`impl`), `utils`, and tests |
| `perf` | Gatling simulations, built only with `-Pperf` |

Base package: `org.ikigaidigital`. The HTTP contract is in `org.ikigaidigital.api`, everything runnable in `org.ikigaidigital` inside `impl`.

### Invariants

- `impl/.../utils/TimeDepositCalculator` is the production calculator and must keep its exact behaviour. Do not refactor its arithmetic. Extend the system behind the `service/InterestCalculator` port instead. Characterization tests in `utils/TimeDepositCalculatorTest` guard it.
- Migrations in `db/src/main/resources/db/changelog` are immutable once applied. Add a new changeset for corrections. Schema changes use `context:schema`; demo seed data uses `context:demo`.
- Table and column names follow the brief (`timeDeposits`, `planType`, ...). Unquoted identifiers fold to lowercase in PostgreSQL and in H2 (`DATABASE_TO_LOWER=TRUE`), and jOOQ renders unquoted names (`RenderQuotedNames.NEVER`) from types generated out of the Liquibase `schema` context.
- The update endpoint is intentionally not idempotent: every call applies one month of interest.
- The update path reads deposits through `findAllForUpdate()`, which applies a pessimistic write lock (`FOR UPDATE`), so concurrent calls are serialized and no update is lost. The read path uses a `LEFT JOIN` to `withdrawals` ordered by deposit and withdrawal IDs.
- "Today" is resolved via an injectable `Clock` configured by `app.clock.zone` (`UTC` by default).
- The `planType` label on `time.deposit.balances.updated` is normalized to `basic`, `student`, `premium`, or `other` to keep metric cardinality bounded.
- Layer DTOs use Lombok classes (no Java `record` types) and live separately from services, controllers, and repositories: HTTP DTOs in `api/dto`, service DTOs in `impl/dto/service`, and persistence DTOs in `impl/dto/repository`.

### Commands

```powershell
# fast suite (unit, slice, H2 repository tests)
.\mvnw.cmd test

# fast subset by naming pattern
.\mvnw.cmd test -Dtest="*Test" "-Dsurefire.failIfNoSpecifiedTests=false"

# full verification: tests + Testcontainers ITs (skipped without Docker) + JaCoCo
.\mvnw.cmd verify

# local jar run with in-memory H2 demo profile
.\mvnw.cmd -pl impl -am package -DskipTests
java -jar impl/target/time-deposit-impl-1.0.0-SNAPSHOT.jar --spring.profiles.active=demo

# load tests against a running stack (default mixed-traffic simulation)
.\mvnw.cmd -pl perf -Pperf gatling:test

# high-contention simulation
.\mvnw.cmd -pl perf -Pperf gatling:test "-Dperf.simulation=org.ikigaidigital.perf.HighContentionUpdateSimulation"

# local stack with Prometheus and Grafana
docker compose up -d --build
```

On Unix use `./mvnw`. The JaCoCo report is at `impl/target/site/jacoco/index.html`.

### Skills

- [add-liquibase-migration](.agents/skills/add-liquibase-migration/SKILL.md) — Add a versioned SQL changeset in `db`, regenerate jOOQ types, update repository DTOs, and verify against H2 and PostgreSQL.
- [add-interest-plan](.agents/skills/add-interest-plan/SKILL.md) — Add or extend an interest plan behind `InterestCalculator` without altering `TimeDepositCalculator`.
- [run-load-tests](.agents/skills/run-load-tests/SKILL.md) — Start the local Docker stack, check readiness, run Gatling simulations, and inspect metrics.

# Assumptions

## API

- The update endpoint is `POST /api/time-deposits/update-balances` with an optional ISO-8601 `date` query parameter. The brief only described the operation, not the HTTP method or the response, so POST was chosen as the non-idempotent action and the response returns the updated deposits.
- The retrieval endpoint wraps the list in an object: `{ "timeDeposits": [...] }`. A wrapper leaves room for pagination or metadata without breaking clients.
- Withdrawals are nested inside their deposit as `id`, `amount` and `date`. `timeDepositId` is implicit in the nesting.
- Balances and amounts are serialized as JSON numbers with two decimals.
- No endpoints were added for creating deposits or withdrawals: the brief asks for exactly two.
- Actuator endpoints (health probes and Prometheus metrics) and the Swagger/OpenAPI documents are operational concerns, not part of the two business REST endpoints.
- A single currency is assumed: balances and withdrawals carry no currency code and no FX conversion happens.

## Persistence

- Table and column names follow the brief exactly (`timeDeposits`, `planType`, `timeDepositId`, ...). PostgreSQL folds unquoted identifiers to lowercase, H2 runs with `DATABASE_TO_LOWER=TRUE`, and jOOQ renders unquoted names (`RenderQuotedNames.NEVER`) from classes generated against the Liquibase `schema` context.
- IDs are supplied by seed data. There is no generation strategy because no endpoint creates rows.
- `balance` and `amount` are `DECIMAL(19, 2)` in the database and `BigDecimal` across API, service and repository DTOs. To preserve the starter's exact behaviour, `TimeDepositCalculator` still runs on `double`: `InterestCalculatorImpl` converts `BigDecimal` to `double` on entry and converts the result back with `BigDecimal.valueOf(...).setScale(2, RoundingMode.HALF_UP)`. As a deliberate trade-off, intermediate `double` arithmetic (including `new BigDecimal(double)` inside the legacy calculator) is subject to IEEE 754 rounding edge cases on boundary `.xx5` values or very large balances; moving to pure `BigDecimal` arithmetic is isolated behind the `InterestCalculator` port.
- Withdrawals do not influence interest. The production calculator ignores them; they are only persisted and returned.
- The demo seed uses fixed dates around December 2026 so results are deterministic. The `demo` profile uses in-memory H2 in PostgreSQL mode for a zero-dependency local run; PostgreSQL is the target engine.

## Behaviour

- Repeated update calls compound interest: each call adds one month, so the endpoint is intentionally not idempotent. This follows from the calculator.
- "Today" is resolved in the configured clock zone (`app.clock.zone`, UTC by default) through an injectable `Clock`.
- Age is whole days between `openedDate` and the as-of date. A deposit opened in the future earns nothing.
- Unknown plan types are stored as-is and earn nothing, as the calculator dictates.
- `lastInterestAppliedDate` is written only when the calculated interest is greater than zero and is never read back by the calculation.
- The update transaction locks the deposit rows with `SELECT ... FOR UPDATE` before calculating. Two concurrent calls must each apply one month, not lose one of the updates. The row set is small, so pessimistic locking is simpler and safer than a retry loop around optimistic versions.

## Security and operations

- HTTP Basic with demo users `viewer` (read) and `operator` (read and update) is a demonstration of role-based access, not a production identity solution.
- An incoming `X-Request-Id` is reused only when it matches `[A-Za-z0-9._-]{1,64}`; otherwise a UUID is generated to prevent log injection.
- CSRF protection is disabled because the API is stateless and uses HTTP Basic without cookies or sessions.
- `404`, `405`, `406` and `415` errors use the same `ApiErrorResponse` payload as business errors instead of the Spring Boot default error body.
- The `planType` metric label is normalized to `basic`, `student`, `premium` or `other` so future plan types cannot create unbounded label cardinality.

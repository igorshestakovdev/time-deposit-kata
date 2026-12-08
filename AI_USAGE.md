# AI Usage

## Initial implementation

- **Agent setup:** Single general-purpose coding agent running in OpenCode (Code Mode), without subagents. The agent inspected the kata repository, created the initial multi-module project, wrote tests, ran Maven builds, and verified HTTP/Swagger/Actuator behavior locally.
- **Model:** DeepSeek V4.1 Flash Free (provider `opencode`, model ID `deepseek-v4.1-flash-free`).
- **Cost:** Free tier (~$0); token counts were not exposed.

## Repository AI setup

- [AGENTS.md](AGENTS.md) defines the module layout, Lombok DTO conventions, blank-line/style rules, project invariants, and verification commands.
- Reusable multi-step procedures live under `.agents/skills/`:
  - [add-liquibase-migration](.agents/skills/add-liquibase-migration/SKILL.md)
  - [add-interest-plan](.agents/skills/add-interest-plan/SKILL.md)
  - [run-load-tests](.agents/skills/run-load-tests/SKILL.md)

## Audit and refactoring pass

- **Agent setup:** Antigravity coding agent reviewing the codebase against the kata brief, [AGENTS.md](AGENTS.md), and observability/Docker requirements, plus a follow-up verification and fix pass.
- **Model:** Gemini 4 Hydrogen (via Antigravity).
- **Changes made:** Replaced Java `record` DTOs with Lombok classes, separated `impl` DTOs into `dto/service` and `dto/repository`, moved calculation utilities into `utils/` and calculator port/adapter into `service/` + `service/impl/` (removing `domain/`), enabled HTTP histogram buckets for Grafana p95 latency, wired env-var overrides in `docker-compose.yml`, added Gatling success-rate assertions, added `.agents/skills/`, fixed Java 17 switch compatibility in `TimeDepositServiceImpl`, unified `406` JSON error responses via `ApiErrorWriter`, switched `ApiErrorResponse` timestamps to UTC, and expanded controller/service/repository/integration test coverage.
- **Cost:** Token/spend telemetry is not exposed to the agent in this session, so exact usage is not recorded.

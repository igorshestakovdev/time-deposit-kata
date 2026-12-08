---
name: run-load-tests
description: Start the Docker Compose stack, verify readiness, run Gatling simulations in the perf module, and inspect metrics.
---

# Run Load Tests Against Local Stack

## Trigger

Use when verifying throughput, latency, or pessimistic lock contention under load.

## Steps

1. Start PostgreSQL, the service, Prometheus, and Grafana:
   `docker compose up -d --build`
2. Wait until the readiness probe reports `UP`:
   `curl -s http://localhost:8080/actuator/health/readiness`
3. Run the mixed-traffic Gatling simulation:
   `.\mvnw.cmd -pl perf -Pperf gatling:test`
4. Run the high-contention concurrent balance update simulation:
   `.\mvnw.cmd -pl perf -Pperf gatling:test "-Dperf.simulation=org.ikigaidigital.perf.HighContentionUpdateSimulation"`

## Verification

1. Confirm all Gatling assertions pass (`gatling:test` exits with code 0) and inspect the HTML reports under `perf/target/gatling/`.
2. Check HTTP request rate, p95 latency, 5xx rate, and `time_deposit_balances_updated_total` in Grafana at `http://localhost:3000/d/time-deposit-overview`.
3. Tear down the stack when finished:
   `docker compose down`

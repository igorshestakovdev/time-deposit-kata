---
name: add-interest-plan
description: Add or extend an interest plan behind InterestCalculator without modifying TimeDeposit or TimeDepositCalculator arithmetic.
---

# Add or Extend an Interest Plan

## Trigger

Use when adding a new time deposit plan type or new interest evaluation criteria.

## Steps

1. Leave `impl/src/main/java/org/ikigaidigital/utils/TimeDeposit.java` and the existing `basic`/`student`/`premium` arithmetic in `TimeDepositCalculator` untouched.
2. Extend or replace the implementation behind `org.ikigaidigital.service.InterestCalculator` (registered in `impl/src/main/java/org/ikigaidigital/config/CalculatorConfig.java`) so legacy plans continue delegating to `TimeDepositCalculator`.
3. Update `TimeDepositServiceImpl.planTypeLabel` to allowlist the new bounded plan name (all unrecognized plans remain mapped to `other` to prevent unbounded metric cardinality).
4. Add unit tests under `impl/src/test/java/org/ikigaidigital/service/impl/` covering the new plan rules and confirming existing characterization tests in `TimeDepositCalculatorTest` still pass.

## Verification

1. Run unit and slice tests:
   `.\mvnw.cmd test -Dtest="*Test" "-Dsurefire.failIfNoSpecifiedTests=false"`
2. Run full verification:
   `.\mvnw.cmd verify`

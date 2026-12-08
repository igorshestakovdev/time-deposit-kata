---
name: add-liquibase-migration
description: Add a versioned Liquibase SQL migration in db, regenerate jOOQ types, update repository DTOs, and verify against H2 and PostgreSQL.
---

# Add a Liquibase Migration

## Trigger

Use when adding or altering database tables, columns, indexes, constraints, or demo seed rows.

## Steps

1. Keep existing SQL files under `db/src/main/resources/db/changelog/` immutable; create a new numbered SQL file (for example `004_<description>.sql`) using `--liquibase formatted sql`.
2. Tag DDL changesets with `context:schema` and local/demo seed changesets with `context:demo`. Include `--rollback` statements for every changeset.
3. Register the new SQL file in `db/src/main/resources/db/changelog/db.changelog-master.yaml` using `relativeToChangelogFile: true`.
4. Regenerate jOOQ types from the migrated `schema` context (handled automatically during `generate-sources` in `impl`):
   `.\mvnw.cmd -pl impl -am test-compile`
5. Update repository DTOs under `impl/src/main/java/org/ikigaidigital/dto/repository/` (Lombok `@Value` classes, no Java `record`) and jOOQ queries/mapping in `TimeDepositRepositoryImpl`.

## Verification

1. Run repository tests against H2 (validates Liquibase + jOOQ queries):
   `.\mvnw.cmd test -Dtest=TimeDepositRepositoryTest`
2. Run the full suite including Testcontainers PostgreSQL integration tests:
   `.\mvnw.cmd verify`

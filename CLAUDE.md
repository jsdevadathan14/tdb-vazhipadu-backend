# tdb-vazhipadu-backend

A vazhipadu (temple offering) booking service: offerings, orders, order search, daily limits,
cancellation and a daily collection report. Each problem (P1–P4) ships as one branch and one PR.

## Stack
- Java 21, Spring Boot 3.5.x, Maven wrapper (`./mvnw`).
- Spring Web, Spring Data JPA, Bean Validation, Flyway, H2.
- Tests: JUnit 5, Spring Boot Test, MockMvc, AssertJ.

## Commands
- Run: `./mvnw spring-boot:run`
- Test: `./mvnw test` (must pass before every PR and every merge)

## Code conventions (the review standard for this repo)
- **Layout:** feature packages under `com.tdb.vazhipadu` (`offering`, `order`, `report`, `common`).
  Flow is controller → service → repository. Controllers stay thin and business rules live in services.
- **API boundary:** request and response DTOs are Java `record`s. JPA entities never leave the service layer.
- **Validation:** Bean Validation on request DTOs. Business rules (inactive offering, daily limit) are
  checked in the service and raised as domain exceptions.
- **Errors:** one `@RestControllerAdvice` maps every error, including validation, malformed JSON,
  not-found, business-rule and unexpected errors, to one JSON shape. Never return a stack trace
  or Spring's default error body.
- **Money:** `BigDecimal` only, scale 2, `RoundingMode.HALF_UP`. Use `DECIMAL(12,2)` columns.
  Never use `double`/`float`. Totals are always computed on the server, never taken from the client.
  An order line keeps the unit price it was booked at.
- **Time:** the business timezone is IST (`Asia/Kolkata`). Inject a `java.time.Clock` bean and never
  call `LocalDate.now()` or `Instant.now()` without it. Store instants in UTC and convert to IST only
  when deciding a business date.
- **Schema:** Flyway migrations only (`src/main/resources/db/migration/V<n>__<desc>.sql`), with
  `spring.jpa.hibernate.ddl-auto=validate`. Never edit a migration that is already merged; add a new one.
  Every common search has a supporting index created in a migration.
- **Paging:** list endpoints are paged and use a deterministic `ORDER BY` that ends with a unique
  tie-breaker (`id`). Page size is capped.
- **Concurrency:** limits that must hold under simultaneous requests are enforced in the database
  (row lock or atomic conditional update inside one transaction), never with JVM `synchronized` or
  an in-memory check-then-act.
- **Transactions:** `@Transactional` on service methods that write. Read-only methods use
  `@Transactional(readOnly = true)`.
- **Tests:** every acceptance criterion has a test that names it. Concurrency tests run real threads
  against the real database and are not wrapped in a test transaction.
- **Config:** no secrets in the repo. Only the default H2 `sa` user with no password.
- Keep comments for the non-obvious "why", not the "what".

## Git & PR workflow
- `main` holds only the initial setup commit plus merged PRs. Never commit or push to `main` directly.
- One branch per problem, cut from the latest `main`: `feature/p1-offerings`,
  `feature/p2-order-search`, `feature/p3-daily-limits`, `feature/p4-cancellation-collection`.
- Commit in small steps with imperative, specific subjects ("Compute order total on server").
  Never use "fix", "changes", "wip" or "final".
- PR bodies follow `.github/pull_request_template.md`: Problem / Assumptions / Decisions & trade-offs / How to test.
- Every PR gets at least one line-level review comment, which is addressed by a follow-up commit or
  a reply before merge. The README links every PR.

# tdb-vazhipadu-backend

A vazhipadu (temple offering) booking service for a temple board. Devotees book offerings such as
Pushpanjali or Archana for a date. Temple staff search orders, enforce daily limits, cancel orders,
and pull a daily collection report.

## Stack
- Java 21, Spring Boot 3.5
- Spring Web, Spring Data JPA, Bean Validation
- H2 (in-memory) with Flyway migrations
- JUnit 5, Spring Boot Test

## Prerequisites
- JDK 21 on `PATH` (Maven is downloaded by the wrapper)

## Run the app
```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```
The API listens on `http://localhost:8080`. The database is in-memory, so data resets on restart.

## Run the tests
```bash
./mvnw test                   # Windows: mvnw.cmd test
```

## Pull requests
- P1 – Offerings and orders API: https://github.com/jsdevadathan14/tdb-vazhipadu-backend/pull/1
- P2 – Order search: https://github.com/jsdevadathan14/tdb-vazhipadu-backend/pull/2
- P3 – Daily limits: https://github.com/jsdevadathan14/tdb-vazhipadu-backend/pull/3
- P4 – Cancellation and daily collection: https://github.com/jsdevadathan14/tdb-vazhipadu-backend/pull/4

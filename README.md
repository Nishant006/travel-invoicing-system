# Travel Invoicing System

**Scaffold only.** A separate Java/Spring project for Take-home B: structured
flight, hotel, rail, and Navan fee transactions, plus frozen invoice snapshots.
The source folder's name mentions inventory, but the assignment explicitly
excludes inventory. No transaction or invoice endpoint, domain table, duplicate
handling, or snapshot behavior is implemented yet.

This foundation follows the airline-ticketing-system's package layering,
Maven wrapper, PostgreSQL, Flyway, Docker, and unit/integration test split. It
does not copy airline booking, seat inventory, scaling infrastructure, or data.

## Stack

Java 21, Spring Boot 4.1.1, Maven 3.10.0, Spring MVC/Validation, Spring Data JPA,
PostgreSQL 16, Flyway, Actuator, JUnit, Testcontainers, Spotless, and JaCoCo.
The brief explicitly permits PostgreSQL and prefers Java + Spring.

## Project structure

```text
.
├── .github/workflows/ci.yml
├── .mvn/wrapper/
├── db/
│   └── migrations/                 # Future versioned SQL; currently empty
├── features/TASK-B/
│   └── assignment-brief.md         # Original assignment, unchanged
├── fixtures/task-b/
│   ├── seed-payloads.json          # Original fixtures, unchanged
│   └── expected-invoice.json
├── hld/                           # Reserved high-level design documentation
├── lld/                           # Reserved low-level design documentation
├── postman/                       # Reserved API collection
├── src/main/java/com/travel/invoicing/
│   ├── TravelInvoicingApplication.java
│   ├── config/
│   ├── controller/
│   ├── dto/{request,response}/
│   ├── entity/
│   ├── exception/
│   ├── model/metadata/
│   ├── repository/{impl,jpa}/
│   ├── service/impl/
│   └── validation/
├── src/main/resources/application.yml
├── src/test/java/com/travel/invoicing/
│   ├── FixtureIntegrityTest.java
│   ├── ScaffoldApplicationTest.java
│   ├── TravelInvoicingApplicationIT.java
│   └── {controller,service,repository,concurrency}/
├── src/test/resources/
├── tests/                         # Required coverage and HTTP walkthrough slot
├── ARCHITECTURE.md
├── Dockerfile
├── docker-compose.yml
├── mvnw
├── mvnw.cmd
└── pom.xml
```

Java package descriptors preserve the intended seams without dummy services or
success-shaped endpoint stubs. Design and implementation planning are deferred.

## Run the scaffold

With a running Docker daemon and Docker Compose v2:

```bash
docker compose up --build -d --wait
```

```bash
curl --fail http://localhost:8081/health
curl --fail http://localhost:8081/health/readiness
```

Only health endpoints are currently available. Readiness checks PostgreSQL;
liveness at `/health/liveness` is independent of database availability.
Compose persists PostgreSQL in a named volume and binds local ports to loopback.
Defaults are application `8081`, database `5433`, database/user/password `travel`,
avoiding the airline project's default ports. These credentials are for local
development only, not a deployment configuration.

Alternatively, with JDK 21:

```bash
docker compose up -d --wait postgres
./mvnw spring-boot:run
```

Use `.env.example` as a template for Compose. Spring Boot does not automatically
read `.env`; export matching variables for the local JVM. Configuration accepts
`APP_PORT`, `POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`,
or the usual `SERVER_PORT` and `SPRING_DATASOURCE_*` overrides.
Do not commit `.env` or credentials. No runtime LLM or vendor key is needed.

Stop this project's containers using `docker compose down`. This preserves data.

## Tests and build

The single command for the complete scaffold suite is:

```bash
./mvnw verify
```

It runs unit/scaffold tests, real-PostgreSQL integration tests, formatting checks,
and coverage reporting. Integration tests require a running Docker daemon.
GitHub Actions is configured to run the same command on an Ubuntu runner.

```bash
./mvnw test                   # Fixture integrity and HTTP boot smoke; no Docker
./mvnw verify -DskipITs       # Build/format/coverage checks without PostgreSQL ITs
./mvnw spotless:apply         # Apply the Java formatter
```

The Docker-independent boot smoke excludes datasource autoconfiguration only in
that test. Runtime configuration and PostgreSQL integration tests do not use an
in-memory database or silently ignore database failures.
The present tests do **not** satisfy the assignment's business acceptance suite;
see [required coverage](tests/README.md).

The executable jar is `target/travel-invoicing-0.0.1-SNAPSHOT.jar`;
coverage is reported under `target/site/jacoco/`.
Maven packages SQL from `db/migrations/` into `classpath:db/migration`.
There are no domain migrations yet; Hibernate validates rather than creates tables.

## Assignment boundaries

The required resource paths are `/transactions` and `/invoices`, with
POST, GET by id, bounded GET list, PATCH, and DELETE for each resource. Do not
inherit the airline project's `/api/v1` prefix by accident.
The five trip seeds total **685.70 EUR**; their totals already include taxes/fees.

The original [brief](features/TASK-B/assignment-brief.md) and fixtures are the
source of truth. [Architecture notes](ARCHITECTURE.md) record current seams,
required invariants, and ambiguities; they are not a completed implementation
plan. API example curls, an executable walkthrough, final architecture decisions,
and business acceptance tests must be added with the implementation.

No login, UI, OCR, receipt upload, inventory, PDF renderer, payments, live booking
providers, Redis, Kafka, distributed locks, or load-test infrastructure is included.
No GitHub remote or push is part of this scaffold step.

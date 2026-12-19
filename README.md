# Travel Invoicing System

A separate Java/Spring project for Take-home B: structured
flight, hotel, rail, and Navan fee transactions, plus frozen invoice snapshots.
The source folder's name mentions inventory, but the assignment explicitly
excludes inventory. Implemented: the schema and every endpoint:
`POST /transactions` with duplicate `external_id` handling, `GET /transactions/{id}`,
`PATCH`/`DELETE /transactions/{id}` (409 when the transaction is on an invoice),
the paginated `GET /transactions`, and `POST /invoices`, `GET /invoices/{id}`,
`PATCH`/`DELETE /invoices/{id}` and the paginated `GET /invoices`.

This foundation follows the airline-ticketing-system's package layering,
Maven wrapper, PostgreSQL, Flyway, Docker, and unit/integration test split. It
does not copy airline booking, seat inventory, scaling infrastructure, or data.

## Stack

Java 21, Spring Boot 4.1.1, Maven 3.10.0, Spring MVC/Validation, Spring Data JPA,
PostgreSQL 16, Flyway, Actuator, JUnit, Testcontainers, ArchUnit, Spotless, and JaCoCo.
The brief explicitly permits PostgreSQL and prefers Java + Spring.

## Project structure

```text
.
├── .github/workflows/ci.yml
├── .mvn/wrapper/
├── db/
│   └── migrations/                 # Flyway SQL: V1 transactions, V2 invoices
├── fixtures/task-b/
│   ├── seed-payloads.json          # Original fixtures, unchanged
│   └── expected-invoice.json
├── hld/architecture.md            # Component diagram
├── lld/design.md                  # Table/model diagram and lock order
├── postman/                       # Postman collection + environment (Newman-runnable)
├── src/main/java/com/travel/invoicing/
│   ├── TravelInvoicingApplication.java
│   ├── config/
│   ├── controller/
│   ├── dto/{request,response}/    # request/metadata: typed metadata validated on input
│   ├── entity/
│   ├── exception/
│   ├── mapper/
│   ├── model/                     # shared enums
│   ├── repository/
│   ├── service/impl/
│   └── validation/
├── src/main/resources/application.yml
├── src/test/java/com/travel/invoicing/
│   ├── ArchitectureTest.java       # ArchUnit layering rules
│   ├── TravelInvoicingApplicationIT.java
│   └── {controller,dto,service,repository,concurrency,validation}/
├── tests/                         # Map of the brief's required tests
├── ARCHITECTURE.md
├── Dockerfile
├── docker-compose.yml
├── mvnw
├── mvnw.cmd
└── pom.xml
```

## Run the API

With a running Docker daemon and Docker Compose v2, one command builds and starts
the API and PostgreSQL:

```bash
docker compose up --build -d --wait
```

```bash
curl --fail http://localhost:8081/health
curl --fail http://localhost:8081/health/readiness
```

Readiness checks PostgreSQL;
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

Stop this project's containers using `docker compose down` (keeps data) or
`docker compose down -v` (also deletes the database volume).

## Tests

One command runs the complete suite:

```bash
./mvnw verify
```

It runs unit tests, real-HTTP integration tests against PostgreSQL
(Testcontainers), formatting checks, and coverage reporting. Integration tests
require a running Docker daemon. GitHub Actions runs the same command.

```bash
./mvnw test                   # Unit and JSON binding tests; no Docker
./mvnw verify -DskipITs       # Build/format/coverage checks without PostgreSQL ITs
./mvnw spotless:apply         # Apply the Java formatter
```

Tests never use an in-memory database. [tests/README.md](tests/README.md) maps
the tests to the required coverage. The executable jar is
`target/travel-invoicing-0.0.1-SNAPSHOT.jar`; coverage is reported under
`target/site/jacoco/`. An optional Postman collection for the running API is in
[postman/README.md](postman/README.md).

## API examples

Run from the repository root against a fresh database (`docker compose down -v`
resets it), with `curl` and `jq` installed. Request bodies come from
`fixtures/task-b/seed-payloads.json`; server ids are kept in shell variables.
Application errors (400, 404, 409) are `application/problem+json`; framework
rejections such as an unknown route or a non-numeric `limit` keep Spring Boot's
default JSON error body.

```bash
BASE=http://localhost:8081
SEEDS=fixtures/task-b/seed-payloads.json
```

Create each transaction type (each returns `201 Created` with a `Location` header):

```bash
FLIGHT=$(jq -c .flight "$SEEDS" | curl -sS "$BASE/transactions" -H 'Content-Type: application/json' --data-binary @- | jq -r .id)
HOTEL=$(jq -c .hotel "$SEEDS" | curl -sS "$BASE/transactions" -H 'Content-Type: application/json' --data-binary @- | jq -r .id)
RAIL=$(jq -c .rail "$SEEDS" | curl -sS "$BASE/transactions" -H 'Content-Type: application/json' --data-binary @- | jq -r .id)
TRIP_FEE=$(jq -c .trip_fee "$SEEDS" | curl -sS "$BASE/transactions" -H 'Content-Type: application/json' --data-binary @- | jq -r .id)
AGENT_CALL_FEE=$(jq -c .agent_call_fee "$SEEDS" | curl -sS "$BASE/transactions" -H 'Content-Type: application/json' --data-binary @- | jq -r .id)
echo "$FLIGHT $HOTEL $RAIL $TRIP_FEE $AGENT_CALL_FEE"
```

Duplicate create: `duplicate_flight` reuses the flight's `external_id`, so this
second POST returns `409` with `existing_id`, and the database still holds one row:

```bash
jq -c .duplicate_flight "$SEEDS" | curl -sS -w '\nHTTP %{http_code}\n' "$BASE/transactions" -H 'Content-Type: application/json' --data-binary @-
docker compose exec postgres psql -U travel -d travel -tAc "SELECT count(*) FROM transactions WHERE external_id = 'flight-TXL-LHR-2026-03-11'"
```

Get and list transactions (`limit` defaults to 50, maximum 100; `limit=1000` returns `400`):

```bash
curl -sS "$BASE/transactions/$FLIGHT" | jq
curl -sS "$BASE/transactions?limit=2&offset=0" | jq
curl -sS -w '\nHTTP %{http_code}\n' "$BASE/transactions?limit=1000"
```

Create an invoice by transaction ids (a single `{"transaction_id": "…"}` also
works), then get and list invoices. The trip's `grand_total` is `685.70` EUR:

```bash
INVOICE=$(curl -sS "$BASE/invoices" -H 'Content-Type: application/json' \
  -d "{\"transaction_ids\": [\"$FLIGHT\", \"$HOTEL\", \"$RAIL\", \"$TRIP_FEE\", \"$AGENT_CALL_FEE\"]}" | jq -r .id)
curl -sS "$BASE/invoices/$INVOICE" | jq
curl -sS "$BASE/invoices?limit=10" | jq
```

PATCH and DELETE of a transaction that is on an invoice both return `409` and change nothing:

```bash
curl -sS -w '\nHTTP %{http_code}\n' -X PATCH "$BASE/transactions/$FLIGHT" -H 'Content-Type: application/json' -d '{"total": 230.00}'
curl -sS -w '\nHTTP %{http_code}\n' -X DELETE "$BASE/transactions/$FLIGHT"
```

PATCH an invoice to replace its transactions; the snapshot is rebuilt from the
stored transactions (`grand_total` becomes `670.70`):

```bash
curl -sS -X PATCH "$BASE/invoices/$INVOICE" -H 'Content-Type: application/json' \
  -d "{\"transaction_ids\": [\"$FLIGHT\", \"$HOTEL\", \"$RAIL\", \"$TRIP_FEE\"]}" | jq .totals
```

The agent call fee is no longer on any invoice, so it can be patched (`200`) and deleted (`204`):

```bash
curl -sS -X PATCH "$BASE/transactions/$AGENT_CALL_FEE" -H 'Content-Type: application/json' -d '{"total": 20.00}' | jq .total
curl -sS -w 'HTTP %{http_code}\n' -X DELETE "$BASE/transactions/$AGENT_CALL_FEE"
```

Delete the invoice (`204`); it is gone (`404`) but its transactions remain:

```bash
curl -sS -w 'HTTP %{http_code}\n' -X DELETE "$BASE/invoices/$INVOICE"
curl -sS -w '\nHTTP %{http_code}\n' "$BASE/invoices/$INVOICE"
curl -sS "$BASE/transactions/$FLIGHT" | jq '{id, total}'
```

## Database and volume

Flyway migrations in `db/migrations/` create the schema; Hibernate only validates
it. `DatabaseSchemaIT` asserts these facts against the live catalog:

- **Unique `external_id`:** constraint `uq_transactions_external_id`, so duplicate
  and concurrent POSTs are resolved by the database.
- **Lookups by id:** `GET /transactions/{id}` and `GET /invoices/{id}` use primary
  keys; tax, fee, and invoice lines are keyed by `(parent id, position)`.
- **"Is this transaction on an invoice?":** `uq_invoice_lines_transaction_invoice`
  on `(transaction_id, invoice_id)`, led by `transaction_id`.
- **Bounded lists:** `ix_transactions_created_at_id` and `ix_invoices_created_at_id`
  on `(created_at DESC, id DESC)`. Lists run one query ordered by those columns with
  `OFFSET ? ROWS FETCH FIRST ? ROWS ONLY` (the SQL-standard `LIMIT`), fetching one
  extra row for `has_more`; there is no `COUNT` and no in-memory paging.

See [db/README.md](db/README.md) and the **High volume** section of
[ARCHITECTURE.md](ARCHITECTURE.md).

## Assignment boundaries

The resource paths are `/transactions` and `/invoices`, with POST, GET by id,
bounded GET list, PATCH, and DELETE for each resource. The five trip seeds total
**685.70 EUR**; their totals already include taxes/fees.

The original brief (kept locally, not published) and the fixtures are the
source of truth. [ARCHITECTURE.md](ARCHITECTURE.md) explains the design choices.

No login, UI, OCR, receipt upload, inventory, PDF renderer, payments, live booking
providers, Redis, Kafka, distributed locks, or load-test infrastructure is included.

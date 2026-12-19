# Architecture

Java 21, Spring Boot (Web MVC, Validation, Data JPA, Actuator), Flyway and
PostgreSQL 16. Layers are `controller` → `service` → `repository` (Spring Data
JPA) → `entity`; request/response DTOs are separate from entities, and
`ArchitectureTest` enforces the layering. Diagrams: `hld/architecture.md`
(components) and `lld/design.md` (tables and models).

## `external_id` uniqueness and concurrent POSTs

`transactions.external_id` has the database constraint `uq_transactions_external_id`.
Create inserts with `saveAndFlush`; it does not check first and then insert. When two
POSTs overlap, PostgreSQL blocks the second insert on the unique index until the
first commits, then raises a unique violation. The service catches only that
constraint, reads the committed row's id and returns **409 Conflict** with
`existing_id` (decision: 409, not 200). If the winning row is deleted before
that lookup, the create is retried once. No Redis, Kafka or lock service is used.
Repeating a body therefore stores exactly one row.

## Tables and models: taxes vs fees and type-specific data

- `transactions` holds identity and shared columns as real columns: `id`,
  `external_id`, `type`, `currency`, `occurred_at`, `total`, `created_at`.
- `transaction_tax_lines (name, rate, amount)` and `transaction_fee_lines
  (name, amount)` are separate child tables, ordered by `position`. They are
  written with the header in one database transaction and removed by
  `ON DELETE CASCADE`.
- `metadata` is a `JSONB` column. The brief allows this when taxes, fees and
  identity are real columns or tables. It is not an untyped blob: the request
  binds `type` to a sealed `TransactionMetadata` with one record per type, and
  Bean Validation checks it before storage. The records are:
  - `FlightMetadata`: origin, destination, fare, and `coupons[]`; each coupon
    has a flight number, from/to and departure/arrival.
  - `HotelMetadata`: property name, `address`, check-in/check-out, nights,
    room rate, and optional `extras`.
  - `RailMetadata`: `legs[]`; a change of train is two legs.
  - `NavanFeeMetadata`: `fee_kind` is `trip_fee` or `agent_call_fee`.

  Unknown types or fee kinds return 400. Extra fields are stored and returned
  unchanged. One shared table plus JSON was chosen over child tables per type or
  STI because it gives one write path, one snapshot copy and an exact GET round
  trip.
- Money is `NUMERIC(19,2)` ↔ `BigDecimal` at scale 2. Tax `rate` is
  `NUMERIC(9,6)`. Input with more decimal places or more integer digits is
  rejected with 400, never rounded. Sums use `BigDecimal`, never `float`.

## Invoice snapshot

- `invoices (id, currency, grand_total, created_at)` stores the header.
- `invoice_lines` holds one row per included transaction, keyed
  `(invoice_id, position)`. It **copies** type, external id, currency,
  occurred_at, total and metadata, and stores the tax and fee lines as JSONB
  arrays.
- The invoice is never rendered by joining to live `transactions`. The tax
  rollup groups by `(name, rate)`, the fee rollup groups by `name`, and per-type
  totals are computed on read from the frozen copy.
- Repeated ids in one request return 409. Mixed currencies return 409.
- Invoice PATCH replaces all lines in one transaction. DELETE cascades only to
  `invoice_lines`.
- Once a transaction is on any invoice, the service's "is this transaction on
  any invoice?" check makes its PATCH and DELETE return 409 without changes.
  `fk_invoice_lines_transaction ... ON DELETE RESTRICT` backs this up in the
  database for DELETE.

## High volume

**What breaks first.**
- *Concurrent PATCH or DELETE* on the same transaction or invoice: without row
  locks, a reader-then-writer race can tear `tax_lines`/`fee_lines`, or let an
  invoice include a transaction that is being edited.
- *Duplicate POST bursts*: these contend on the unique index. The loser waits
  for the winner's commit, so long transactions would increase latency.
- *Large lists*: unbounded or `COUNT(*)` queries, and deep `OFFSET` scans.
- Connection-pool exhaustion follows from any of the above holding locks too long.

**What was done.**
- Every mutation runs in one short database transaction. It takes
  `SELECT … FOR NO KEY UPDATE` row locks in a fixed order: the invoice, then
  its transactions in ascending id order. This order prevents deadlocks, and
  last write wins without tearing. Tests: `concurrency/*IT`.
- `GET /transactions/{id}` and `GET /invoices/{id}` read the header and its lines
  in one read-only `REPEATABLE READ` transaction, so a concurrent PATCH or DELETE
  can never produce a response that mixes two versions.
- An invoice request takes at most 1000 `transaction_ids` (more → 400), which
  bounds the rows one request locks and stays far below PostgreSQL's
  bind-parameter limit.
- Indexes:
  - primary keys back `GET /transactions/{id}` and `GET /invoices/{id}`;
  - `uq_transactions_external_id` handles duplicates;
  - `uq_invoice_lines_transaction_invoice (transaction_id, invoice_id)` serves
    the billed check;
  - `ix_transactions_created_at_id` and `ix_invoices_created_at_id` back the lists.
- Lists take `limit` 1..100 (default 50) and `offset` ≥ 0; out-of-range values
  return 400. Each list is one query: `ORDER BY created_at DESC, id DESC OFFSET ?
  ROWS FETCH FIRST limit+1 ROWS ONLY`, with no `COUNT(*)`. The extra row sets
  `has_more`. Items are summaries, so no child rows are loaded. Hibernate JDBC
  batching (50) with the driver's `reWriteBatchedInserts` sends line inserts as
  multi-row `INSERT`s.
- Trade-off: deep offsets still scan the skipped index entries. A keyset cursor
  on `(created_at, id)` would remove that cost but is not required by the brief.

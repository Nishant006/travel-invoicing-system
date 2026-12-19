# Database

PostgreSQL 16 is the selected runtime database. Compose persists its data in a
named volume. Flyway owns executable SQL in `migrations/`; Maven places those
files at `classpath:db/migration`. Hibernate uses `ddl-auto=validate`.

Migrations (do not add a second schema initializer):

- `V1__transactions.sql` — `transactions` (unique `external_id`, list index),
  `transaction_tax_lines`, `transaction_fee_lines`.
- `V2__invoices.sql` — `invoices`, snapshot `invoice_lines` (FK to
  `transactions` `ON DELETE RESTRICT`, unique `(transaction_id, invoice_id)`,
  which also serves the "is this transaction invoiced" lookup) with copied
  tax/fee lines as JSONB arrays. Rollups and per-type totals are computed from
  the snapshot on read.

Money is `NUMERIC(19,2)`; tax `rate` is `NUMERIC(9,6)`. `DatabaseSchemaIT`
asserts these guarantees against the live catalog.

The assignment fixtures are request examples, not automatic database seeds.
PostgreSQL integration tests use an isolated Testcontainers database rather than
the developer's database.

# Test boundaries

## Present evidence

`TravelInvoicingApplicationIT` checks real PostgreSQL connectivity, `/health`,
and database-aware HTTP readiness via Testcontainers; it fails if Docker is absent.

`TransactionControllerIT` covers create/read of every seed type, duplicate
`external_id` (409 with the existing id, one row), missing ids, unknown types and
fee kinds, and request validation. `TransactionAtomicityIT` proves child-write
rollback; `ConcurrentDuplicateCreateIT` races concurrent duplicate POSTs against
the database constraint.

`TransactionMutationIT` covers PATCH (partial updates, wholesale list and metadata
replacement, metadata checked against the stored type, explicit `null` and identity
fields rejected, rollback) and DELETE, including 404s and 409 for a transaction on an
invoice created through `POST /invoices`; the 409 leaves the transaction and the
invoice snapshot totals unchanged.
`TransactionListIT` covers the transaction list: default 50, `has_more`, offsets,
limit 100, out-of-range 400s, and a single bounded SQL query.
`ConcurrentTransactionMutationIT` races overlapping PATCHes and PATCH against DELETE
on one transaction and checks that no torn or orphaned lines remain.

`InvoiceCalculatorTest` checks rollup grouping, per-type and fee-kind totals, and
the supported grand-total range. `InvoiceControllerIT` covers the trip invoice
against `expected-invoice.json` (all five seeds, separate rollups, 685.70 EUR),
snapshot independence after a direct database update of the flight (still 220.00),
EUR/USD create returning 409, missing and repeated ids, invalid body shapes,
error precedence, and a GET that reads only the invoice tables.
`InvoiceMutationIT` covers invoice PATCH (snapshot rebuilt from current transactions,
single-id body, dropped transactions editable again, EUR/USD 409 and range 400 leaving
the prior invoice unchanged, error precedence) and DELETE (invoice and snapshot lines
removed, transactions still GET, a transaction on another invoice stays billed, 404).
`InvoiceListIT` covers the invoice list: default 50, `has_more`, offsets, limit 1000
and other out-of-range 400s, and a single bounded SQL query.
`ConcurrentInvoiceMutationIT` races invoice create against transaction PATCH and
DELETE, overlapping invoice PATCHes, and invoice PATCH against DELETE, and checks that
no billed transaction changes and no torn or orphaned snapshot lines remain.

`ArchitectureTest` (ArchUnit) enforces controller → service → repository layering:
only controllers use services, only services use repositories, controllers never use
entities, and entities, repositories and enums never depend on request/response DTOs.

Run all tests with `./mvnw verify`; use `./mvnw test` for the Docker-independent
subset. Surefire runs `*Test`, Failsafe runs `*IT`. The GitHub workflow runs verify.

Executable tests live in `src/test/java/com/travel/invoicing/`. The manual curl
walkthrough (every operation, duplicate create with a row count, billed 409s) is the
"API examples" section of the root `README.md`; `postman/` holds the same flow as a
Postman collection with assertions (see `postman/README.md`).

# Test boundaries

## Present evidence

`FixtureIntegrityTest` checks packaged fixtures, all five trip amounts, the
685.70 EUR gross total, required metadata families, and duplicate identity.
It validates source material, **not API implementation**.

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
invoice (the invoice line is seeded directly until the invoice API exists).
`TransactionListIT` covers the transaction list: default 50, `has_more`, offsets,
limit 100, out-of-range 400s, and a single bounded SQL query.
`ConcurrentTransactionMutationIT` races overlapping PATCHes and PATCH against DELETE
on one transaction and checks that no torn or orphaned lines remain.

Run all tests with `./mvnw verify`; use `./mvnw test` for the Docker-independent
subset. Surefire runs `*Test`, Failsafe runs `*IT`. The GitHub workflow runs verify.

## Required acceptance coverage, still to implement

| Requirement | Required evidence |
|---|---|
| Trip invoice | All five seeds, separate rollups, gross total exactly 685.70 EUR |
| Snapshot independence | Directly mutate stored flight after invoicing; snapshot contribution remains 220.00 |
| Mixed currency | EUR/USD create returns 409; replacement also leaves prior invoice unchanged |
| Billed PATCH | 409 over HTTP after `POST /invoices`; transaction and invoice unchanged |
| Billed DELETE | 409 over HTTP after `POST /invoices`; transaction still exists |
| Invoice DELETE | Invoice/snapshots removed; underlying transactions still GET |
| Bounded invoice list | Defaults to 50, rejects limit 1000, and paginates in SQL |

Also cover repeated ids on one invoice, invoice PATCH snapshot rebuilding,
overlapping invoice PATCH/DELETE, and cross-resource races between invoicing and
transaction mutation.

Executable tests live in `src/test/java/com/travel/invoicing/`. This directory is reserved for
the later curl/IntelliJ HTTP walkthrough, including duplicate create and billed
409 examples. There is deliberately no fake smoke script for unimplemented APIs.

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

Run all tests with `./mvnw verify`; use `./mvnw test` for the Docker-independent
subset. Surefire runs `*Test`, Failsafe runs `*IT`. The GitHub workflow runs verify.

## Required acceptance coverage, still to implement

| Requirement | Required evidence |
|---|---|
| Trip invoice | All five seeds, separate rollups, gross total exactly 685.70 EUR |
| Snapshot independence | Directly mutate stored flight after invoicing; snapshot contribution remains 220.00 |
| Mixed currency | EUR/USD create returns 409; replacement also leaves prior invoice unchanged |
| Billed PATCH | 409; transaction and invoice unchanged |
| Billed DELETE | 409; transaction still exists |
| Invoice DELETE | Invoice/snapshots removed; underlying transactions still GET |
| Bounded lists | Both resources default to 50, cap/reject limit 1000, and paginate in SQL |

Also cover repeated ids on one invoice, uninvoiced PATCH/DELETE,
invoice PATCH snapshot rebuilding, overlapping PATCH/DELETE, and cross-resource
races between invoicing and transaction mutation.

Executable tests live in `src/test/java/com/travel/invoicing/`. This directory is reserved for
the later curl/IntelliJ HTTP walkthrough, including duplicate create and billed
409 examples. There is deliberately no fake smoke script for unimplemented APIs.

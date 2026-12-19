# Test boundaries

## Present scaffold evidence

`FixtureIntegrityTest` checks packaged fixtures, all five trip amounts, the
685.70 EUR gross total, required metadata families, and duplicate identity.
It validates source material, **not API implementation**.

`ScaffoldApplicationTest` starts a real HTTP server and checks `/health` with
datasource autoconfiguration excluded in that test only. It needs no Docker.
`TravelInvoicingApplicationIT` checks real PostgreSQL connectivity and
database-aware HTTP readiness via Testcontainers; it fails if Docker is absent.

Run all tests with `./mvnw verify`; use `./mvnw test` for the Docker-independent
subset. Surefire runs `*Test`, Failsafe runs `*IT`. The GitHub workflow runs verify.

## Required acceptance coverage, still to implement

| Requirement | Required evidence |
|---|---|
| Create/read all types | Flight coupons/number, hotel name/address, two rail legs, trip fee and agent-call fee round-trip through HTTP/storage |
| Duplicate identity | Second valid POST returns existing id and leaves one database row |
| Trip invoice | All five seeds, separate rollups, gross total exactly 685.70 EUR |
| Snapshot independence | Directly mutate stored flight after invoicing; snapshot contribution remains 220.00 |
| Mixed currency | EUR/USD create returns 409; replacement also leaves prior invoice unchanged |
| Concurrent duplicate | Two overlapping valid POSTs leave exactly one row, exercising the database constraint |
| Billed PATCH | 409; transaction and invoice unchanged |
| Billed DELETE | 409; transaction still exists |
| Invoice DELETE | Invoice/snapshots removed; underlying transactions still GET |
| Bounded lists | Both resources default to 50, cap/reject limit 1000, and paginate in SQL |

Also cover missing ids, unknown types/fee kinds, required metadata validation,
atomic child-write rollback, repeated ids on one invoice, uninvoiced PATCH/DELETE,
invoice PATCH snapshot rebuilding, overlapping PATCH/DELETE, and cross-resource
races between invoicing and transaction mutation.

Use `src/test/java/com/travel/invoicing/` for executable tests, with reserved
controller/service/repository/concurrency packages. This directory is reserved for
the later curl/IntelliJ HTTP walkthrough, including duplicate create and billed
409 examples. There is deliberately no fake smoke script for unimplemented APIs.

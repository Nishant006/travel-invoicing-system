# Architecture baseline

**Status: scaffold, not a completed design or assignment submission.**
Java 21 / Spring Boot / PostgreSQL match the reference airline project and are
permitted by the brief. There are no transaction or invoice tables/services yet.
Detailed design and execution planning remain deferred.

## Current seams

`controller` and `dto` reserve HTTP contracts; `service` reserves application
contracts with implementations in `service.impl`; `model` reserves
framework-independent values and typed metadata. `repository` reserves storage
contracts, `repository.impl` adapters, and `repository.jpa` Spring Data internals.
`entity` reserves persistence mappings. Validation, configuration, and explicit
error translation have separate packages. No empty implementation classes are
registered as beans. Only the application entry point and Actuator health run.

Flyway will own SQL from `db/migrations/`; JPA is set to validate, OSIV is off.
PostgreSQL is durable in Compose. The normal application requires a database.

## Required tables and models, not yet implemented

The design must represent transaction identity/header and **separate** tax and
fee lists; typed flight metadata (OD, fare, coupons, flight number), hotel metadata
(name, address, stay, optional extras), rail legs, and both Navan fee kinds.
The brief allows typed child tables or queryable JSON for metadata, but not an
opaque untyped string. Storage representation is still to be decided.

Invoices need stored headers, independent transaction snapshots (including all
metadata and tax/fee lines), separate rollups, and totals. A snapshot must not be
rendered from a live transaction join. Invoice deletion must retain transactions.
The transaction membership lookup must support the billed update/delete guard.

## Required identity, atomicity, and money guarantees

`external_id` needs a database unique constraint and conflict handling that returns
the existing id even for overlapping creates. Header and child writes, invoice
replacement, and deletes must be atomic. A public PATCH/DELETE of any transaction
on an invoice must return 409 without changing it. Invoice creation/replacement
must coordinate with transaction mutation, not merely perform an unlocked check.

Money must use `BigDecimal`/SQL decimal or minor units, never floating-point sums.
The exact scale/rounding policy, duplicate response choice (409 or existing 200),
repeated invoice-id policy, and name/rate rollup normalization remain undecided.
Gross totals already include taxes and fees: the five seeds sum to 685.70 EUR.
Mixed-currency invoices must return 409 without modifying existing snapshots.

## High volume

Required, but **not implemented**: a unique index on `external_id`, primary-key
lookups, an invoice membership index on transaction id, and database-level bounded
list queries (default 50, maximum 100). Pagination must never load the whole table.
The final design must cover deterministic ordering and concurrent PATCH/DELETE.
Hot transaction/invoice locks, duplicate-constraint contention, database connection
capacity, and large-offset scans are potential first bottlenecks, not problems
that adding Redis/Kafka would address. The current pool limit is not a throughput
guarantee; the final High volume section must describe actual SQL/index choices.

## Brief/fixture details to resolve during implementation

The snapshot acceptance test asks to change a stored flight after invoicing, while
the required public PATCH must reject that change. Test snapshot independence with
a deliberate direct database mutation; separately test the public 409 guard.
The `duplicate_flight` example has empty coupons and an extra `comment`; preserve
the fixture unchanged, but use the original valid flight body for the mandatory
same-body duplicate/concurrency tests. Decide/document validation precedence for
the supplied duplicate example rather than accidentally testing only invalid input.
Fixture dates are historical examples, not a requirement to reject past trips.

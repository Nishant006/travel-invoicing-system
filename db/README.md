# Database

PostgreSQL 16 is the selected runtime database. Compose persists its data in a
named volume. Flyway owns executable SQL in `migrations/`; Maven places those
files at `classpath:db/migration`. Hibernate uses `ddl-auto=validate`.

There are intentionally **no domain migrations yet**. Do not add a second schema
initializer or copy the airline schema. Transaction/tax/fee/metadata mappings,
invoice snapshots, uniqueness, membership indexes, and list indexes belong to
the later design and implementation step.

The assignment fixtures are request examples, not automatic database seeds.
PostgreSQL integration tests use an isolated Testcontainers database rather than
the developer's database.

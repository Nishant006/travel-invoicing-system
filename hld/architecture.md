# High-level design

The design decisions and the **High volume** section are in
[`../ARCHITECTURE.md`](../ARCHITECTURE.md). This page only shows the components.

```mermaid
flowchart LR
    Client[HTTP client] --> TC["TransactionController<br/>/transactions"]
    Client --> IC["InvoiceController<br/>/invoices"]
    Client --> H["Actuator<br/>/health"]
    TC --> TS[TransactionService]
    IC --> IS[InvoiceService]
    IS --> CALC["InvoiceCalculator<br/>rollups + totals"]
    TS --> TR[TransactionRepository]
    TS --> IR[InvoiceRepository]
    IS --> TR
    IS --> IR
    TR --> DB[("PostgreSQL 16<br/>Flyway-managed")]
    IR --> DB
    TC -. errors .-> GEH["GlobalExceptionHandler<br/>application/problem+json"]
    IC -. errors .-> GEH
```

- Services own the database transactions and row locks. Controllers only bind,
  validate and map HTTP.
- `TransactionService` checks `InvoiceRepository` to reject PATCH/DELETE of a
  billed transaction with 409.
- `InvoiceService` locks and reads current transactions, then copies them into
  invoice lines (the snapshot). It never reads them back through a join.

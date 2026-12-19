# Low-level design

Rationale is in [`../ARCHITECTURE.md`](../ARCHITECTURE.md); the DDL is in
[`../db/migrations/`](../db/migrations/). This page maps the tables to the JPA
model.

```mermaid
erDiagram
    transactions ||--o{ transaction_tax_lines : "tax_lines"
    transactions ||--o{ transaction_fee_lines : "fee_lines"
    invoices ||--|{ invoice_lines : "lines (snapshot)"
    transactions ||--o{ invoice_lines : "transaction_id (RESTRICT)"
    transactions {
        varchar id PK "txn_ + UUID"
        varchar external_id UK "uq_transactions_external_id"
        varchar type "flight | hotel | rail | navan_fee"
        varchar currency
        timestamptz occurred_at
        numeric total "19,2"
        jsonb metadata "typed per type"
        timestamptz created_at "ix_transactions_created_at_id"
    }
    transaction_tax_lines {
        varchar transaction_id PK,FK
        int position PK
        text name
        numeric rate "9,6 nullable"
        numeric amount "19,2"
    }
    transaction_fee_lines {
        varchar transaction_id PK,FK
        int position PK
        text name
        numeric amount "19,2"
    }
    invoices {
        varchar id PK "inv_ + UUID"
        varchar currency
        numeric grand_total "19,2"
        timestamptz created_at "ix_invoices_created_at_id"
    }
    invoice_lines {
        varchar invoice_id PK,FK
        int position PK
        varchar transaction_id FK "uq_invoice_lines_transaction_invoice"
        varchar type
        varchar external_id
        varchar currency
        timestamptz occurred_at
        numeric total "19,2"
        jsonb metadata
        jsonb tax_lines "copied array"
        jsonb fee_lines "copied array"
    }
```

| Table | JPA mapping |
|---|---|
| `transactions` | `TransactionEntity` |
| `transaction_tax_lines`, `transaction_fee_lines` | `@ElementCollection` + `@OrderColumn` of `TaxLineEmbeddable` / `FeeLineEmbeddable` |
| `invoices` | `InvoiceEntity` |
| `invoice_lines` | `@ElementCollection` + `@OrderColumn` of `InvoiceLineEmbeddable`; tax and fee lines are `@JdbcTypeCode(SqlTypes.JSON_ARRAY)` |

Request metadata is bound to the sealed `TransactionMetadata`
(`FlightMetadata`, `HotelMetadata`, `RailMetadata`, `NavanFeeMetadata`) by
Jackson on `type`, and validated with Bean Validation. It is then stored as
JSONB, extra fields included.

| Operation | Locks, in order |
|---|---|
| Transaction PATCH/DELETE | the transaction row |
| Invoice create | its transactions, ascending id |
| Invoice PATCH | the invoice row, then its transactions, ascending id |
| Invoice DELETE | the invoice row |

-- Invoices are frozen snapshots: every billed value is copied, never joined live
-- (brief L141, L164; decisions D03, D15, D17, D26).

CREATE TABLE invoices (
    id           VARCHAR(40)    NOT NULL,
    currency     VARCHAR(3)     NOT NULL,
    grand_total  NUMERIC(19, 2) NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL,
    updated_at   TIMESTAMPTZ    NOT NULL,
    CONSTRAINT pk_invoices PRIMARY KEY (id),
    CONSTRAINT ck_invoices_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_invoices_grand_total CHECK (grand_total >= 0)
);

CREATE INDEX ix_invoices_created_at_id ON invoices (created_at DESC, id DESC);

-- Pooled allocation (INCREMENT BY 50) keeps JDBC insert batching available (D26).
CREATE SEQUENCE invoice_lines_id_seq INCREMENT BY 50;

CREATE TABLE invoice_lines (
    id              BIGINT         NOT NULL,
    invoice_id      VARCHAR(40)    NOT NULL,
    transaction_id  VARCHAR(40)    NOT NULL,
    position        INTEGER        NOT NULL,
    type            VARCHAR(16)    NOT NULL,
    external_id     VARCHAR(255)   NOT NULL,
    currency        VARCHAR(3)     NOT NULL,
    occurred_at     TIMESTAMPTZ    NOT NULL,
    total           NUMERIC(19, 2) NOT NULL,
    metadata        JSONB          NOT NULL,
    CONSTRAINT pk_invoice_lines PRIMARY KEY (id),
    CONSTRAINT fk_invoice_lines_invoice FOREIGN KEY (invoice_id)
        REFERENCES invoices (id) ON DELETE CASCADE,
    CONSTRAINT fk_invoice_lines_transaction FOREIGN KEY (transaction_id)
        REFERENCES transactions (id) ON DELETE RESTRICT,
    CONSTRAINT uq_invoice_lines_invoice_transaction UNIQUE (invoice_id, transaction_id),
    CONSTRAINT ck_invoice_lines_position CHECK (position >= 0),
    CONSTRAINT ck_invoice_lines_type CHECK (type IN ('flight', 'hotel', 'rail', 'navan_fee')),
    CONSTRAINT ck_invoice_lines_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_invoice_lines_total CHECK (total >= 0),
    CONSTRAINT ck_invoice_lines_metadata CHECK (jsonb_typeof(metadata) = 'object')
);

-- "Is this transaction on an invoice?" (brief L181).
CREATE INDEX ix_invoice_lines_transaction_id ON invoice_lines (transaction_id);

CREATE TABLE invoice_line_tax_lines (
    invoice_line_id BIGINT         NOT NULL,
    position        INTEGER        NOT NULL,
    name            TEXT           NOT NULL,
    rate            NUMERIC(9, 6),
    amount          NUMERIC(19, 2) NOT NULL,
    CONSTRAINT pk_invoice_line_tax_lines PRIMARY KEY (invoice_line_id, position),
    CONSTRAINT fk_invoice_line_tax_lines_line FOREIGN KEY (invoice_line_id)
        REFERENCES invoice_lines (id) ON DELETE CASCADE,
    CONSTRAINT ck_invoice_line_tax_lines_position CHECK (position >= 0),
    CONSTRAINT ck_invoice_line_tax_lines_rate CHECK (rate >= 0),
    CONSTRAINT ck_invoice_line_tax_lines_amount CHECK (amount >= 0)
);

CREATE TABLE invoice_line_fee_lines (
    invoice_line_id BIGINT         NOT NULL,
    position        INTEGER        NOT NULL,
    name            TEXT           NOT NULL,
    amount          NUMERIC(19, 2) NOT NULL,
    CONSTRAINT pk_invoice_line_fee_lines PRIMARY KEY (invoice_line_id, position),
    CONSTRAINT fk_invoice_line_fee_lines_line FOREIGN KEY (invoice_line_id)
        REFERENCES invoice_lines (id) ON DELETE CASCADE,
    CONSTRAINT ck_invoice_line_fee_lines_position CHECK (position >= 0),
    CONSTRAINT ck_invoice_line_fee_lines_amount CHECK (amount >= 0)
);

CREATE TABLE invoice_tax_rollups (
    invoice_id VARCHAR(40)    NOT NULL,
    position   INTEGER        NOT NULL,
    name       TEXT           NOT NULL,
    rate       NUMERIC(9, 6),
    amount     NUMERIC(19, 2) NOT NULL,
    CONSTRAINT pk_invoice_tax_rollups PRIMARY KEY (invoice_id, position),
    CONSTRAINT fk_invoice_tax_rollups_invoice FOREIGN KEY (invoice_id)
        REFERENCES invoices (id) ON DELETE CASCADE,
    CONSTRAINT ck_invoice_tax_rollups_position CHECK (position >= 0),
    CONSTRAINT ck_invoice_tax_rollups_rate CHECK (rate >= 0),
    CONSTRAINT ck_invoice_tax_rollups_amount CHECK (amount >= 0)
);

CREATE TABLE invoice_fee_rollups (
    invoice_id VARCHAR(40)    NOT NULL,
    position   INTEGER        NOT NULL,
    name       TEXT           NOT NULL,
    amount     NUMERIC(19, 2) NOT NULL,
    CONSTRAINT pk_invoice_fee_rollups PRIMARY KEY (invoice_id, position),
    CONSTRAINT fk_invoice_fee_rollups_invoice FOREIGN KEY (invoice_id)
        REFERENCES invoices (id) ON DELETE CASCADE,
    CONSTRAINT ck_invoice_fee_rollups_position CHECK (position >= 0),
    CONSTRAINT ck_invoice_fee_rollups_amount CHECK (amount >= 0)
);

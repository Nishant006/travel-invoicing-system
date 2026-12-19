CREATE TABLE invoices (
    id           VARCHAR(40)    NOT NULL,
    currency     VARCHAR(3)     NOT NULL,
    grand_total  NUMERIC(19, 2) NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pk_invoices PRIMARY KEY (id),
    CONSTRAINT ck_invoices_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_invoices_grand_total CHECK (grand_total >= 0)
);

CREATE INDEX ix_invoices_created_at_id ON invoices (created_at DESC, id DESC);

CREATE TABLE invoice_lines (
    invoice_id      VARCHAR(40)    NOT NULL,
    position        INTEGER        NOT NULL,
    transaction_id  VARCHAR(40)    NOT NULL,
    type            VARCHAR(16)    NOT NULL,
    external_id     VARCHAR(255)   NOT NULL,
    currency        VARCHAR(3)     NOT NULL,
    occurred_at     TIMESTAMPTZ    NOT NULL,
    total           NUMERIC(19, 2) NOT NULL,
    metadata        JSONB          NOT NULL,
    tax_lines       JSONB          NOT NULL,
    fee_lines       JSONB          NOT NULL,
    CONSTRAINT pk_invoice_lines PRIMARY KEY (invoice_id, position),
    CONSTRAINT fk_invoice_lines_invoice FOREIGN KEY (invoice_id)
        REFERENCES invoices (id) ON DELETE CASCADE,
    CONSTRAINT fk_invoice_lines_transaction FOREIGN KEY (transaction_id)
        REFERENCES transactions (id) ON DELETE RESTRICT,
    CONSTRAINT uq_invoice_lines_invoice_transaction UNIQUE (invoice_id, transaction_id),
    CONSTRAINT ck_invoice_lines_position CHECK (position >= 0),
    CONSTRAINT ck_invoice_lines_type CHECK (type IN ('flight', 'hotel', 'rail', 'navan_fee')),
    CONSTRAINT ck_invoice_lines_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_invoice_lines_total CHECK (total >= 0),
    CONSTRAINT ck_invoice_lines_metadata CHECK (jsonb_typeof(metadata) = 'object'),
    CONSTRAINT ck_invoice_lines_tax_lines CHECK (jsonb_typeof(tax_lines) = 'array'),
    CONSTRAINT ck_invoice_lines_fee_lines CHECK (jsonb_typeof(fee_lines) = 'array')
);

CREATE INDEX ix_invoice_lines_transaction_id ON invoice_lines (transaction_id);

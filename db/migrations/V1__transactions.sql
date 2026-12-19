-- Travel transactions: identity, money and tax/fee lines are real columns/tables;
-- only the type-specific breakdown is JSONB (brief L98; decisions D05, D14, D26).

CREATE TABLE transactions (
    id           VARCHAR(40)    NOT NULL,
    external_id  VARCHAR(255)   NOT NULL,
    type         VARCHAR(16)    NOT NULL,
    currency     VARCHAR(3)     NOT NULL,
    occurred_at  TIMESTAMPTZ    NOT NULL,
    total        NUMERIC(19, 2) NOT NULL,
    metadata     JSONB          NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL,
    updated_at   TIMESTAMPTZ    NOT NULL,
    CONSTRAINT pk_transactions PRIMARY KEY (id),
    CONSTRAINT uq_transactions_external_id UNIQUE (external_id),
    CONSTRAINT ck_transactions_type CHECK (type IN ('flight', 'hotel', 'rail', 'navan_fee')),
    CONSTRAINT ck_transactions_currency CHECK (currency ~ '^[A-Z]{3}$'),
    CONSTRAINT ck_transactions_total CHECK (total >= 0),
    CONSTRAINT ck_transactions_metadata CHECK (jsonb_typeof(metadata) = 'object')
);

CREATE INDEX ix_transactions_created_at_id ON transactions (created_at DESC, id DESC);

CREATE TABLE transaction_tax_lines (
    transaction_id VARCHAR(40)    NOT NULL,
    position       INTEGER        NOT NULL,
    name           TEXT           NOT NULL,
    rate           NUMERIC(9, 6),
    amount         NUMERIC(19, 2) NOT NULL,
    CONSTRAINT pk_transaction_tax_lines PRIMARY KEY (transaction_id, position),
    CONSTRAINT fk_transaction_tax_lines_transaction FOREIGN KEY (transaction_id)
        REFERENCES transactions (id) ON DELETE CASCADE,
    CONSTRAINT ck_transaction_tax_lines_position CHECK (position >= 0),
    CONSTRAINT ck_transaction_tax_lines_rate CHECK (rate >= 0),
    CONSTRAINT ck_transaction_tax_lines_amount CHECK (amount >= 0)
);

CREATE TABLE transaction_fee_lines (
    transaction_id VARCHAR(40)    NOT NULL,
    position       INTEGER        NOT NULL,
    name           TEXT           NOT NULL,
    amount         NUMERIC(19, 2) NOT NULL,
    CONSTRAINT pk_transaction_fee_lines PRIMARY KEY (transaction_id, position),
    CONSTRAINT fk_transaction_fee_lines_transaction FOREIGN KEY (transaction_id)
        REFERENCES transactions (id) ON DELETE CASCADE,
    CONSTRAINT ck_transaction_fee_lines_position CHECK (position >= 0),
    CONSTRAINT ck_transaction_fee_lines_amount CHECK (amount >= 0)
);

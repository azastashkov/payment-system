CREATE TABLE accounts (
    account_id    UUID PRIMARY KEY,
    account_type  VARCHAR(32) NOT NULL CHECK (account_type IN ('CUSTOMER','MERCHANT','PSP_CLEARING','FEE','SUSPENSE')),
    owner_ref_id  UUID,
    currency      CHAR(3) NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (account_type, owner_ref_id, currency)
);

CREATE TABLE journal_entries (
    entry_id      UUID PRIMARY KEY,
    txn_ref       UUID NOT NULL,
    txn_type      VARCHAR(32) NOT NULL,
    description   VARCHAR(256),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_journal_entries_txn_ref ON journal_entries(txn_ref);

CREATE TABLE journal_lines (
    line_id     BIGSERIAL PRIMARY KEY,
    entry_id    UUID NOT NULL REFERENCES journal_entries(entry_id),
    account_id  UUID NOT NULL REFERENCES accounts(account_id),
    debit       NUMERIC(19, 4) NOT NULL DEFAULT 0,
    credit      NUMERIC(19, 4) NOT NULL DEFAULT 0,
    currency    CHAR(3) NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (debit >= 0 AND credit >= 0),
    CHECK (debit = 0 OR credit = 0)
);

CREATE INDEX idx_journal_lines_entry_id ON journal_lines(entry_id);
CREATE INDEX idx_journal_lines_account_created ON journal_lines(account_id, created_at);

-- Deferred constraint: sum(debit) = sum(credit) per entry, checked at commit
CREATE OR REPLACE FUNCTION verify_double_entry() RETURNS trigger AS $$
DECLARE
    total_debit NUMERIC(19,4);
    total_credit NUMERIC(19,4);
BEGIN
    SELECT COALESCE(SUM(debit), 0), COALESCE(SUM(credit), 0)
      INTO total_debit, total_credit
      FROM journal_lines
     WHERE entry_id = NEW.entry_id;
    IF total_debit <> total_credit THEN
        RAISE EXCEPTION 'Double-entry imbalance for entry % : debit=%, credit=%',
            NEW.entry_id, total_debit, total_credit;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER trg_double_entry
    AFTER INSERT ON journal_lines
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION verify_double_entry();

CREATE TABLE processed_messages (
    message_id   VARCHAR(128) PRIMARY KEY,
    topic        VARCHAR(128) NOT NULL,
    partition    INT NOT NULL,
    kafka_offset BIGINT NOT NULL,
    payment_id   UUID,
    order_id     UUID,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_processed_msgs_payment ON processed_messages(payment_id) WHERE payment_id IS NOT NULL;

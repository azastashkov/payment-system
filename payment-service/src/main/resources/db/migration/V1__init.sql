CREATE TABLE payments (
    payment_id        UUID PRIMARY KEY,
    idempotency_key   VARCHAR(128) NOT NULL UNIQUE,
    buyer_id          UUID NOT NULL,
    seller_id         UUID NOT NULL,
    amount            NUMERIC(19, 4) NOT NULL CHECK (amount > 0),
    currency          CHAR(3) NOT NULL,
    type              VARCHAR(16) NOT NULL CHECK (type IN ('PAY_IN', 'PAY_OUT')),
    current_state     VARCHAR(32) NOT NULL,
    created_at        TIMESTAMPTZ NOT NULL,
    updated_at        TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_payments_seller_id ON payments(seller_id);
CREATE INDEX idx_payments_buyer_id ON payments(buyer_id);
CREATE INDEX idx_payments_state_created ON payments(current_state, created_at DESC);

CREATE TABLE payment_orders (
    order_id                  UUID PRIMARY KEY,
    payment_id                UUID NOT NULL REFERENCES payments(payment_id),
    seller_wallet_account_id  UUID NOT NULL,
    amount                    NUMERIC(19, 4) NOT NULL,
    currency                  CHAR(3) NOT NULL,
    status                    VARCHAR(32) NOT NULL,
    psp_reference             VARCHAR(128) UNIQUE,
    attempt_count             INT NOT NULL DEFAULT 0,
    last_error                TEXT,
    created_at                TIMESTAMPTZ NOT NULL,
    updated_at                TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_orders_payment_id ON payment_orders(payment_id);
CREATE INDEX idx_orders_status_updated ON payment_orders(status, updated_at);

CREATE TABLE payment_state_log (
    id              BIGSERIAL PRIMARY KEY,
    payment_id      UUID NOT NULL,
    order_id        UUID,
    state           VARCHAR(32) NOT NULL,
    previous_state  VARCHAR(32),
    reason          VARCHAR(256),
    metadata        JSONB,
    occurred_at     TIMESTAMPTZ NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_state_log_payment_id ON payment_state_log(payment_id, occurred_at);
CREATE INDEX idx_state_log_order_id ON payment_state_log(order_id) WHERE order_id IS NOT NULL;

-- Enforce append-only on payment_state_log via trigger
CREATE OR REPLACE FUNCTION reject_state_log_modification() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'payment_state_log is append-only';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_state_log_no_update
    BEFORE UPDATE ON payment_state_log
    FOR EACH ROW EXECUTE FUNCTION reject_state_log_modification();

CREATE TRIGGER trg_state_log_no_delete
    BEFORE DELETE ON payment_state_log
    FOR EACH ROW EXECUTE FUNCTION reject_state_log_modification();

CREATE TABLE idempotency_keys (
    key            VARCHAR(128) PRIMARY KEY,
    request_hash   CHAR(64) NOT NULL,
    payment_id     UUID,
    response       JSONB,
    status_code    INT,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_idempotency_expires_at ON idempotency_keys(expires_at);

CREATE TABLE outbox (
    id              BIGSERIAL PRIMARY KEY,
    aggregate_id    UUID NOT NULL,
    aggregate_type  VARCHAR(64) NOT NULL,
    topic           VARCHAR(128) NOT NULL,
    partition_key   VARCHAR(128) NOT NULL,
    payload         JSONB NOT NULL,
    headers         JSONB,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ
);

CREATE INDEX idx_outbox_unpublished ON outbox(created_at) WHERE published_at IS NULL;

CREATE TABLE processed_messages (
    message_id   VARCHAR(128) PRIMARY KEY,
    topic        VARCHAR(128) NOT NULL,
    partition    INT NOT NULL,
    kafka_offset BIGINT NOT NULL,
    payment_id   UUID,
    order_id     UUID,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_processed_messages_payment ON processed_messages(payment_id) WHERE payment_id IS NOT NULL;

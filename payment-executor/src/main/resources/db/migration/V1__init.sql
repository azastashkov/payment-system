CREATE TABLE processed_messages (
    message_id   VARCHAR(128) PRIMARY KEY,
    topic        VARCHAR(128) NOT NULL,
    partition    INT NOT NULL,
    kafka_offset BIGINT NOT NULL,
    payment_id   UUID,
    order_id     UUID,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_processed_messages_order ON processed_messages(order_id) WHERE order_id IS NOT NULL;

CREATE TABLE order_attempts (
    id                  BIGSERIAL PRIMARY KEY,
    order_id            UUID NOT NULL,
    attempt_count       INT NOT NULL DEFAULT 0,
    last_attempted_at   TIMESTAMPTZ,
    last_error          TEXT,
    next_attempt_after  TIMESTAMPTZ,
    UNIQUE (order_id)
);

CREATE INDEX idx_order_attempts_next ON order_attempts(next_attempt_after) WHERE next_attempt_after IS NOT NULL;

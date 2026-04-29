CREATE TABLE wallets (
    wallet_id   UUID PRIMARY KEY,
    merchant_id UUID NOT NULL,
    currency    CHAR(3) NOT NULL,
    balance     NUMERIC(19, 4) NOT NULL DEFAULT 0 CHECK (balance >= 0),
    version     BIGINT NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (merchant_id, currency)
);

CREATE INDEX idx_wallets_merchant_id ON wallets(merchant_id);

CREATE TABLE wallet_transactions (
    tx_id            UUID PRIMARY KEY,
    wallet_id        UUID NOT NULL REFERENCES wallets(wallet_id),
    payment_id       UUID NOT NULL,
    type             VARCHAR(16) NOT NULL CHECK (type IN ('CREDIT','DEBIT','HOLD','RELEASE')),
    amount           NUMERIC(19, 4) NOT NULL,
    running_balance  NUMERIC(19, 4) NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (wallet_id, payment_id, type)
);

CREATE INDEX idx_wallet_tx_wallet_created ON wallet_transactions(wallet_id, created_at);

CREATE TABLE user_payment_totals (
    user_id           UUID NOT NULL,
    currency          CHAR(3) NOT NULL,
    total_paid_amount NUMERIC(19, 4) NOT NULL DEFAULT 0,
    payment_count     BIGINT NOT NULL DEFAULT 0,
    last_paid_at      TIMESTAMPTZ,
    PRIMARY KEY (user_id, currency)
);

CREATE TABLE processed_messages (
    message_id   VARCHAR(128) PRIMARY KEY,
    topic        VARCHAR(128) NOT NULL,
    partition    INT NOT NULL,
    kafka_offset BIGINT NOT NULL,
    payment_id   UUID,
    order_id     UUID,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

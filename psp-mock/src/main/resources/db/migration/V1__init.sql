CREATE TABLE psp_transactions (
    psp_ref_id          UUID PRIMARY KEY,
    external_ref_id     UUID NOT NULL UNIQUE,
    amount              NUMERIC(19, 4) NOT NULL,
    currency            CHAR(3) NOT NULL,
    operation           VARCHAR(16) NOT NULL,
    status              VARCHAR(16) NOT NULL CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'UNKNOWN')),
    simulated_delay_ms  INT,
    failure_reason      VARCHAR(128),
    created_at          TIMESTAMPTZ NOT NULL,
    updated_at          TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_psp_tx_status_created ON psp_transactions(status, created_at);
CREATE INDEX idx_psp_tx_created_at ON psp_transactions(created_at);

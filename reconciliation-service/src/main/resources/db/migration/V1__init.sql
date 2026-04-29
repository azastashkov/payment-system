CREATE TABLE reconciliation_runs (
    run_id              UUID PRIMARY KEY,
    run_type            VARCHAR(32) NOT NULL,
    window_start        TIMESTAMPTZ NOT NULL,
    window_end          TIMESTAMPTZ NOT NULL,
    started_at          TIMESTAMPTZ NOT NULL,
    completed_at        TIMESTAMPTZ,
    status              VARCHAR(16) NOT NULL,
    total_psp           INT NOT NULL DEFAULT 0,
    total_internal      INT NOT NULL DEFAULT 0,
    discrepancy_count   INT NOT NULL DEFAULT 0,
    summary             JSONB
);

CREATE INDEX idx_runs_started_at ON reconciliation_runs(started_at DESC);

CREATE TABLE reconciliation_discrepancies (
    discrepancy_id     UUID PRIMARY KEY,
    run_id             UUID NOT NULL REFERENCES reconciliation_runs(run_id),
    classification     VARCHAR(32) NOT NULL,
    order_id           UUID,
    psp_ref_id         UUID,
    expected           JSONB,
    actual             JSONB,
    severity           VARCHAR(16) NOT NULL,
    resolution_status  VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_discrepancies_run ON reconciliation_discrepancies(run_id);
CREATE INDEX idx_discrepancies_classification ON reconciliation_discrepancies(classification);

CREATE TABLE shedlock (
    name        VARCHAR(64) NOT NULL,
    lock_until  TIMESTAMP NOT NULL,
    locked_at   TIMESTAMP NOT NULL,
    locked_by   VARCHAR(255) NOT NULL,
    PRIMARY KEY (name)
);

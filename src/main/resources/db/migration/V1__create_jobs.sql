CREATE TABLE jobs (
    id UUID PRIMARY KEY,
    type VARCHAR(32) NOT NULL,
    priority VARCHAR(32) NOT NULL,
    priority_score INTEGER NOT NULL,
    payload JSONB NOT NULL,
    idempotency_key VARCHAR(128),
    max_attempts INTEGER NOT NULL CHECK (max_attempts > 0),
    attempts INTEGER NOT NULL CHECK (attempts >= 0),
    status VARCHAR(32) NOT NULL,
    scheduled_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    started_at TIMESTAMPTZ,
    finished_at TIMESTAMPTZ,
    locked_by VARCHAR(128),
    locked_until TIMESTAMPTZ,
    last_error TEXT,
    CONSTRAINT jobs_attempts_not_over_max CHECK (attempts <= max_attempts),
    CONSTRAINT jobs_status_valid CHECK (
        status IN ('QUEUED', 'RUNNING', 'RETRY_SCHEDULED', 'COMPLETED', 'DEAD_LETTER', 'CANCELLED')
    ),
    CONSTRAINT jobs_type_valid CHECK (
        type IN ('EMAIL', 'WEBHOOK', 'REPORT')
    ),
    CONSTRAINT jobs_priority_valid CHECK (
        priority IN ('LOW', 'NORMAL', 'HIGH', 'CRITICAL')
    )
);

CREATE UNIQUE INDEX uq_jobs_idempotency_key
    ON jobs (idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX idx_jobs_pick_due
    ON jobs (status, scheduled_at, priority_score DESC, created_at ASC);

CREATE INDEX idx_jobs_status_created
    ON jobs (status, created_at DESC);

CREATE INDEX idx_jobs_type_created
    ON jobs (type, created_at DESC);

CREATE INDEX idx_jobs_locked_until
    ON jobs (locked_until)
    WHERE status = 'RUNNING';

CREATE TABLE audit_log (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    decision    TEXT        NOT NULL,
    score       INTEGER     NOT NULL,
    reasons     TEXT        NOT NULL,
    latency_ms  BIGINT      NOT NULL,
    prompt_hash CHAR(64)    NOT NULL
);

COMMENT ON COLUMN audit_log.reasons IS 'Comma-separated rule codes';
COMMENT ON COLUMN audit_log.prompt_hash IS 'HMAC-SHA256 of the prompt. The text itself is never stored.';

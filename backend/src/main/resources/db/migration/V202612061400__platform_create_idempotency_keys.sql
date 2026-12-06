-- Idempotency keys (INV-07, ADR-0014, lesson G4.12 6.3). One row per key a caller has used: a retry with the
-- same key and the same request gets the stored response back instead of doing the work again.
--
-- The row is claimed with INSERT ... ON CONFLICT DO NOTHING inside the business transaction and its response is
-- written before that transaction commits. So no other transaction ever sees a row without a response, and a
-- second request with the same key waits on the primary key until the first one commits or rolls back.
CREATE TABLE platform.idempotency_keys
(
    -- Whose key it is (the signed-in user): two people who pick the same key must not see each other's result.
    scope           TEXT        NOT NULL,
    idempotency_key UUID        NOT NULL,
    -- SHA-256 of the operation and its input: the same key sent with another request is refused (422).
    request_hash    CHAR(64)    NOT NULL,
    -- Null only inside the claiming transaction, between the claim and the end of the work.
    response        JSONB,
    created_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_idempotency_keys PRIMARY KEY (scope, idempotency_key)
);

-- For the job that will delete keys older than the retry window (architecture.md 6, 24 hours).
CREATE INDEX ix_idempotency_keys_created_at ON platform.idempotency_keys (created_at);

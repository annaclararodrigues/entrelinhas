-- Refresh tokens (RN07-RN10): only the SHA-256 hash is stored. Revoked tokens stay until they
-- expire, because a revoked token presented again is how reuse is detected
CREATE TABLE refresh_tokens (
    id             uuid        PRIMARY KEY,
    reader_id      uuid        NOT NULL,
    token_hash     char(64)    NOT NULL,
    family_id      uuid        NOT NULL,
    expires_at     timestamptz NOT NULL,
    revoked_at     timestamptz,
    revoked_reason varchar(20),
    created_at     timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_reader FOREIGN KEY (reader_id) REFERENCES readers (id) ON DELETE CASCADE,
    CONSTRAINT ck_refresh_tokens_revoked_reason CHECK (revoked_reason IN ('ROTATED', 'LOGOUT', 'REUSE')),
    -- Revoked always comes with a reason, and a valid token has neither
    CONSTRAINT ck_refresh_tokens_revocation CHECK ((revoked_at IS NULL) = (revoked_reason IS NULL))
);

CREATE INDEX ix_refresh_tokens_family_id ON refresh_tokens (family_id);
-- Postgres does not index foreign keys; this one serves the cascade and "revoke all of a reader"
CREATE INDEX ix_refresh_tokens_reader_id ON refresh_tokens (reader_id);

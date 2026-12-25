-- Separate assistant grant, default closed. Additive only; do not modify existing account/sync tables.
CREATE TABLE assistant_grant (
    coach_id TEXT PRIMARY KEY REFERENCES coach(id) ON DELETE CASCADE,
    enabled BOOLEAN NOT NULL DEFAULT false,
    schedule_read BOOLEAN NOT NULL DEFAULT false,
    revision BIGINT NOT NULL DEFAULT 0 CHECK (revision >= 0)
);
CREATE TABLE assistant_device_session (
    coach_id TEXT PRIMARY KEY REFERENCES assistant_grant(coach_id) ON DELETE CASCADE,
    token_hash BYTEA NOT NULL UNIQUE CHECK (octet_length(token_hash) = 32),
    issued_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL CHECK (expires_at > issued_at AND expires_at <= issued_at + interval '720 hours')
);
CREATE TABLE assistant_grant_audit (
    id BIGSERIAL PRIMARY KEY,
    coach_id TEXT NOT NULL REFERENCES assistant_grant(coach_id) ON DELETE CASCADE,
    action TEXT NOT NULL CHECK (action IN ('grant_enabled','grant_disabled','device_revoked','device_paired','device_logout')),
    at TIMESTAMPTZ NOT NULL
);
CREATE INDEX assistant_grant_audit_owner ON assistant_grant_audit(coach_id, id DESC);

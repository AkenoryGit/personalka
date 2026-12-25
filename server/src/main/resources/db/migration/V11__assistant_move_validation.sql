-- Validation-only command intent; no schedule mutation, no automatic permission for existing accounts.
-- This scope has no production UI/config wiring while remote commit/conflict protocol is incomplete.
ALTER TABLE assistant_grant ADD COLUMN schedule_move_validation BOOLEAN NOT NULL DEFAULT false;

CREATE TABLE assistant_move_intent (
    command_id TEXT PRIMARY KEY,
    coach_id TEXT NOT NULL REFERENCES assistant_grant(coach_id) ON DELETE CASCADE,
    grant_revision BIGINT NOT NULL,
    session_hash BYTEA NOT NULL CHECK (octet_length(session_hash) = 32),
    preview_hash BYTEA NOT NULL CHECK (octet_length(preview_hash) = 32),
    mobile_session_id BIGINT NOT NULL,
    device_id TEXT NOT NULL,
    training_id TEXT NOT NULL,
    local_coach_id TEXT NOT NULL,
    source_seq BIGINT NOT NULL,
    source_version INTEGER NOT NULL,
    source_updated_at BIGINT NOT NULL,
    old_start TEXT NOT NULL,
    new_start TEXT NOT NULL,
    duration_min INTEGER NOT NULL CHECK (duration_min BETWEEN 5 AND 600),
    type_id TEXT NOT NULL,
    location_id TEXT NOT NULL,
    issued_at BIGINT NOT NULL,
    expires_at BIGINT NOT NULL CHECK (expires_at > issued_at AND expires_at - issued_at <= 300000),
    state TEXT NOT NULL CHECK (state IN ('QUEUED','VALIDATED','CONFLICT','EXPIRED','REVOKED')),
    validation_result TEXT,
    completed_at BIGINT
);
CREATE INDEX assistant_move_intent_owner_state ON assistant_move_intent(coach_id, state, issued_at);

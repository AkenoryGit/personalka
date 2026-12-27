-- Default-off independent result create permission. No grant backfill; no ordinary record rewrite.
ALTER TABLE assistant_grant ADD COLUMN result_competition_create BOOLEAN NOT NULL DEFAULT false;

-- Explicit capability reports of current bound installations, no data payload, no ordinary session restriction.
CREATE TABLE assistant_result_device_ready_proof (
    coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
    session_id BIGINT NOT NULL,
    installation_id TEXT NOT NULL,
    device_id TEXT NOT NULL,
    epoch TEXT NOT NULL,
    cursor BIGINT NOT NULL CHECK(cursor>=0),
    registry_count INTEGER NOT NULL CHECK(registry_count BETWEEN 0 AND 20000),
    registry_digest TEXT NOT NULL CHECK(registry_digest ~ '^[0-9a-f]{64}
    reported_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY(coach_id,session_id)
);

-- Encrypted result draft. A queued command is not a result row; no visible production route by migration.
CREATE TABLE assistant_result_create_intent (
    command_id TEXT PRIMARY KEY,
    coach_id TEXT NOT NULL REFERENCES assistant_grant(coach_id) ON DELETE CASCADE,
    epoch TEXT NOT NULL,
    grant_revision BIGINT NOT NULL CHECK(grant_revision>=0),
    mobile_session_id BIGINT NOT NULL,
    installation_id TEXT NOT NULL,
    device_id TEXT NOT NULL,
    local_coach_id TEXT NOT NULL,
    client_id TEXT NOT NULL,
    client_seq BIGINT NOT NULL CHECK(client_seq>0),
    client_version INTEGER NOT NULL CHECK(client_version>0),
    client_updated_at BIGINT NOT NULL CHECK(client_updated_at>0),
    result_id TEXT NOT NULL,
    issued_at BIGINT NOT NULL CHECK(issued_at>0),
    expires_at BIGINT NOT NULL CHECK(expires_at>issued_at AND expires_at-issued_at<=300000),
    state TEXT NOT NULL CHECK(state IN ('QUEUED','RESERVED','COMMITTED','ACKNOWLEDGED','CONFLICT','REVOKED','EXPIRED')),
    browser_hash BYTEA NOT NULL CHECK(octet_length(browser_hash)=32),
    preview_hash BYTEA NOT NULL CHECK(octet_length(preview_hash)=32),
    payload_key_id TEXT NOT NULL,
    payload_nonce BYTEA,
    payload_cipher BYTEA,
    submitted_hash BYTEA,
    receipt JSONB,
    acknowledged_at BIGINT,
    payload_retired_at BIGINT,
    CONSTRAINT assistant_result_payload_shape CHECK(
      (payload_nonce IS NOT NULL AND octet_length(payload_nonce)=12 AND payload_cipher IS NOT NULL AND payload_retired_at IS NULL)
      OR (state='ACKNOWLEDGED' AND payload_nonce IS NULL AND payload_cipher IS NULL AND payload_retired_at IS NOT NULL AND payload_retired_at>0)
    ),
    CONSTRAINT assistant_result_receipt_shape CHECK(
      (state IN ('COMMITTED','ACKNOWLEDGED') AND receipt IS NOT NULL AND submitted_hash IS NOT NULL AND octet_length(submitted_hash)=32)
      OR (state NOT IN ('COMMITTED','ACKNOWLEDGED') AND receipt IS NULL AND submitted_hash IS NULL)
    ),
    CONSTRAINT assistant_result_ack_shape CHECK((state='ACKNOWLEDGED' AND acknowledged_at IS NOT NULL AND acknowledged_at>0) OR (state<>'ACKNOWLEDGED' AND acknowledged_at IS NULL)),
    UNIQUE (coach_id,result_id)
);
CREATE INDEX assistant_result_owner_state ON assistant_result_create_intent(coach_id,state,issued_at);
),
    reported_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY(coach_id,session_id)
);

-- Encrypted result draft. A queued command is not a result row; no visible production route by migration.
CREATE TABLE assistant_result_create_intent (
    command_id TEXT PRIMARY KEY,
    coach_id TEXT NOT NULL REFERENCES assistant_grant(coach_id) ON DELETE CASCADE,
    epoch TEXT NOT NULL,
    grant_revision BIGINT NOT NULL CHECK(grant_revision>=0),
    mobile_session_id BIGINT NOT NULL,
    installation_id TEXT NOT NULL,
    device_id TEXT NOT NULL,
    local_coach_id TEXT NOT NULL,
    client_id TEXT NOT NULL,
    client_seq BIGINT NOT NULL CHECK(client_seq>0),
    client_version INTEGER NOT NULL CHECK(client_version>0),
    client_updated_at BIGINT NOT NULL CHECK(client_updated_at>0),
    result_id TEXT NOT NULL,
    issued_at BIGINT NOT NULL CHECK(issued_at>0),
    expires_at BIGINT NOT NULL CHECK(expires_at>issued_at AND expires_at-issued_at<=300000),
    state TEXT NOT NULL CHECK(state IN ('QUEUED','RESERVED','COMMITTED','ACKNOWLEDGED','CONFLICT','REVOKED','EXPIRED')),
    browser_hash BYTEA NOT NULL CHECK(octet_length(browser_hash)=32),
    preview_hash BYTEA NOT NULL CHECK(octet_length(preview_hash)=32),
    payload_key_id TEXT NOT NULL,
    payload_nonce BYTEA,
    payload_cipher BYTEA,
    submitted_hash BYTEA,
    receipt JSONB,
    acknowledged_at BIGINT,
    payload_retired_at BIGINT,
    CONSTRAINT assistant_result_payload_shape CHECK(
      (payload_nonce IS NOT NULL AND octet_length(payload_nonce)=12 AND payload_cipher IS NOT NULL AND payload_retired_at IS NULL)
      OR (state='ACKNOWLEDGED' AND payload_nonce IS NULL AND payload_cipher IS NULL AND payload_retired_at IS NOT NULL AND payload_retired_at>0)
    ),
    CONSTRAINT assistant_result_receipt_shape CHECK(
      (state IN ('COMMITTED','ACKNOWLEDGED') AND receipt IS NOT NULL AND submitted_hash IS NOT NULL AND octet_length(submitted_hash)=32)
      OR (state NOT IN ('COMMITTED','ACKNOWLEDGED') AND receipt IS NULL AND submitted_hash IS NULL)
    ),
    CONSTRAINT assistant_result_ack_shape CHECK((state='ACKNOWLEDGED' AND acknowledged_at IS NOT NULL AND acknowledged_at>0) OR (state<>'ACKNOWLEDGED' AND acknowledged_at IS NULL)),
    UNIQUE (coach_id,result_id)
);
CREATE INDEX assistant_result_owner_state ON assistant_result_create_intent(coach_id,state,issued_at);

-- Additive, empty unless the owner explicitly connects an MCP client.
CREATE TABLE assistant_mcp_connection (
    id TEXT PRIMARY KEY,
    coach_id TEXT NOT NULL REFERENCES assistant_grant(coach_id) ON DELETE CASCADE,
    client_id TEXT NOT NULL,
    redirect_uri TEXT NOT NULL,
    audience TEXT NOT NULL,
    grant_revision BIGINT NOT NULL,
    scope TEXT NOT NULL CHECK(scope IN ('read','work')),
    code_hash BYTEA UNIQUE,
    challenge TEXT NOT NULL,
    access_hash BYTEA UNIQUE,
    refresh_hash BYTEA UNIQUE,
    created_ms BIGINT NOT NULL,
    access_until BIGINT NOT NULL,
    revoked_ms BIGINT,
    UNIQUE(coach_id,id)
);
-- Retain only spent refresh hashes until the connection reaches its absolute lifetime.
CREATE TABLE assistant_mcp_spent_refresh (
    fingerprint BYTEA PRIMARY KEY,
    coach_id TEXT NOT NULL,
    connection_id TEXT NOT NULL,
    expires_ms BIGINT NOT NULL,
    FOREIGN KEY(coach_id,connection_id) REFERENCES assistant_mcp_connection(coach_id,id) ON DELETE CASCADE
);
CREATE TABLE assistant_mcp_batch (
    id TEXT PRIMARY KEY,
    coach_id TEXT NOT NULL,
    connection_id TEXT NOT NULL,
    request_key TEXT NOT NULL,
    request_hash BYTEA NOT NULL,
    created_ms BIGINT NOT NULL,
    deadline_ms BIGINT NOT NULL,
    state TEXT NOT NULL CHECK(state IN ('PREVIEW','WAITING','SUBMITTED','CONFLICT','CANCELLED','EXPIRED','REVOKED')),
    decided_ms BIGINT,
    key_id TEXT NOT NULL,
    nonce BYTEA,
    cipher BYTEA,
    FOREIGN KEY(coach_id,connection_id) REFERENCES assistant_mcp_connection(coach_id,id) ON DELETE CASCADE,
    UNIQUE(connection_id,request_key),
    CHECK ((state IN ('PREVIEW','WAITING'))=(cipher IS NOT NULL AND nonce IS NOT NULL))
);
CREATE UNIQUE INDEX one_waiting_mcp_batch ON assistant_mcp_batch(coach_id) WHERE state='WAITING';
CREATE TABLE assistant_mcp_row (
    batch_id TEXT NOT NULL REFERENCES assistant_mcp_batch(id) ON DELETE CASCADE,
    line INTEGER NOT NULL,
    outcome TEXT NOT NULL,
    command_id TEXT UNIQUE REFERENCES assistant_linked_result_create_intent(command_id) ON DELETE CASCADE,
    move_id TEXT UNIQUE REFERENCES assistant_move_write_intent(command_id) ON DELETE CASCADE,
    CHECK (command_id IS NULL OR move_id IS NULL),
    PRIMARY KEY(batch_id,line)
);

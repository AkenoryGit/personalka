-- Isolated synthetic proof only. No UI, activation, real enrollment or production command route.
-- Persistent owner fence must never be enabled with a legacy rollback binary.
CREATE TABLE owner_sync_fence (
    coach_id TEXT PRIMARY KEY REFERENCES coach(id) ON DELETE CASCADE,
    epoch TEXT NOT NULL
);
CREATE TABLE owner_sync_cas_receipt (
    coach_id TEXT NOT NULL REFERENCES owner_sync_fence(coach_id) ON DELETE CASCADE,
    epoch TEXT NOT NULL,
    operation_id TEXT NOT NULL,
    session_id BIGINT NOT NULL,
    device_id TEXT NOT NULL,
    request_hash BYTEA NOT NULL CHECK(octet_length(request_hash)=32),
    canonical_seq BIGINT NOT NULL,
    canonical_version BIGINT NOT NULL,
    canonical_updated_at BIGINT NOT NULL,
    PRIMARY KEY(coach_id,epoch,operation_id)
);

-- Isolated synthetic atomic diary CAS proof. No real scope UI/activation or browser route.
ALTER TABLE assistant_grant ADD COLUMN diary_read BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE assistant_grant ADD COLUMN diary_create BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE owner_sync_reserved_row DROP CONSTRAINT owner_sync_reserved_row_entity_check;
ALTER TABLE owner_sync_reserved_row ADD CONSTRAINT owner_sync_reserved_row_entity_check CHECK(entity IN ('training','participation','client'));
CREATE TABLE assistant_diary_wire_proof_intent (
  command_id TEXT PRIMARY KEY,
  coach_id TEXT NOT NULL REFERENCES assistant_grant(coach_id) ON DELETE CASCADE,
  epoch TEXT NOT NULL,
  grant_revision BIGINT NOT NULL,
  mobile_session_id BIGINT NOT NULL,
  device_id TEXT NOT NULL,
  local_coach_id TEXT NOT NULL,
  training_id TEXT NOT NULL,
  client_id TEXT NOT NULL,
  participation_id TEXT NOT NULL,
  next_id TEXT NOT NULL,
  source_seq BIGINT NOT NULL,
  source_version INTEGER NOT NULL,
  source_updated_at BIGINT NOT NULL,
  source_start TEXT NOT NULL,
  participation_seq BIGINT NOT NULL,
  participation_version INTEGER NOT NULL,
  participation_updated_at BIGINT NOT NULL,
  next_seq BIGINT NOT NULL,
  next_version INTEGER NOT NULL,
  next_updated_at BIGINT NOT NULL,
  next_start TEXT NOT NULL,
  fact TEXT NOT NULL CHECK(length(fact) BETWEEN 1 AND 4096),
  behavior TEXT NOT NULL CHECK(length(behavior) BETWEEN 1 AND 4096),
  next_plan TEXT NOT NULL CHECK(length(next_plan) BETWEEN 1 AND 4096),
  deps_stamp TEXT NOT NULL,
  issued_at BIGINT NOT NULL,
  expires_at BIGINT NOT NULL CHECK(expires_at > issued_at AND expires_at-issued_at <= 300000),
  state TEXT NOT NULL CHECK(state IN ('QUEUED','RESERVED','COMMITTED','ACKNOWLEDGED','CONFLICT','REVOKED','EXPIRED')),
  receipt JSONB
);
CREATE INDEX assistant_diary_wire_owner_state ON assistant_diary_wire_proof_intent(coach_id,state,issued_at);

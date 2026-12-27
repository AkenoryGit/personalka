-- Extend the guarded registry to live result rows. No existing records or grants are rewritten.
ALTER TABLE owner_protected_row_proof DROP CONSTRAINT owner_protected_row_proof_entity_check;
ALTER TABLE owner_protected_row_proof ADD CONSTRAINT owner_protected_row_proof_entity_check
 CHECK(entity IN ('training','participation','client','result'));

ALTER TABLE owner_sync_reserved_row DROP CONSTRAINT owner_sync_reserved_row_entity_check;
ALTER TABLE owner_sync_reserved_row ADD CONSTRAINT owner_sync_reserved_row_entity_check
 CHECK(entity IN ('training','participation','client','result'));

-- Conservative same-day competition result key, scoped only to a protected owner.
-- This is NOT a global uniqueness constraint on manually entered results.
CREATE TABLE owner_result_reservation_proof (
 coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
 row_id TEXT NOT NULL,
 epoch TEXT NOT NULL,
 command_id TEXT NOT NULL,
 duplicate_hash BYTEA NOT NULL CHECK(octet_length(duplicate_hash)=32),
 committed_seq BIGINT CHECK(committed_seq>0),
 PRIMARY KEY(coach_id,row_id),
 UNIQUE(coach_id,duplicate_hash),
 UNIQUE(coach_id,command_id)
);

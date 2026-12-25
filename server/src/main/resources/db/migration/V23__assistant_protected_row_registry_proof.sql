-- Isolated persistent protected-row boundary; no existing rows or grants are changed.
CREATE TABLE owner_protected_row_proof (
 coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
 entity TEXT NOT NULL CHECK(entity IN ('training','participation','client')),
 row_id TEXT NOT NULL,
 epoch TEXT NOT NULL,
 initial_seq BIGINT NOT NULL CHECK(initial_seq>0),
 PRIMARY KEY(coach_id,entity,row_id)
);
CREATE TABLE owner_protected_ordinary_receipt_proof (
 coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
 entity TEXT NOT NULL,
 row_id TEXT NOT NULL,
 operation_id TEXT NOT NULL,
 installation_id TEXT NOT NULL,
 session_id BIGINT NOT NULL,
 device_id TEXT NOT NULL,
 request_hash BYTEA NOT NULL CHECK(octet_length(request_hash)=32),
 canonical_seq BIGINT NOT NULL,
 canonical_version BIGINT NOT NULL,
 canonical_updated_at BIGINT NOT NULL,
 PRIMARY KEY(coach_id,entity,row_id,operation_id),
 FOREIGN KEY(coach_id,entity,row_id) REFERENCES owner_protected_row_proof(coach_id,entity,row_id) ON DELETE CASCADE
);

-- Additive, empty linked-result guard. Existing V28 result registry and grants untouched.
ALTER TABLE owner_protected_row_proof DROP CONSTRAINT owner_protected_row_proof_entity_check;
ALTER TABLE owner_protected_row_proof ADD CONSTRAINT owner_protected_row_proof_entity_check
 CHECK(entity IN ('training','participation','client','result','competition_start'));
ALTER TABLE owner_sync_reserved_row DROP CONSTRAINT owner_sync_reserved_row_entity_check;
ALTER TABLE owner_sync_reserved_row ADD CONSTRAINT owner_sync_reserved_row_entity_check
 CHECK(entity IN ('training','participation','client','result','competition_start'));

CREATE TABLE owner_linked_competition_result_proof (
 coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
 start_id TEXT NOT NULL,
 result_id TEXT NOT NULL,
 epoch TEXT NOT NULL,
 command_id TEXT NOT NULL,
 entry_id TEXT NOT NULL,
 competition_id TEXT NOT NULL,
 client_id TEXT NOT NULL,
 start_seq BIGINT NOT NULL CHECK(start_seq>0),
 entry_seq BIGINT NOT NULL CHECK(entry_seq>0),
 competition_seq BIGINT NOT NULL CHECK(competition_seq>0),
 client_seq BIGINT NOT NULL CHECK(client_seq>0),
 start_immutable_hash BYTEA NOT NULL CHECK(octet_length(start_immutable_hash)=32),
 result_payload_hash BYTEA NOT NULL CHECK(octet_length(result_payload_hash)=32),
 committed_start_seq BIGINT,
 committed_result_seq BIGINT,
 PRIMARY KEY(coach_id,start_id),
 UNIQUE(coach_id,result_id),
 UNIQUE(coach_id,command_id),
 FOREIGN KEY(coach_id,result_id) REFERENCES owner_result_reservation_proof(coach_id,row_id),
 CONSTRAINT linked_result_commit_pair CHECK(
   (committed_start_seq IS NULL AND committed_result_seq IS NULL) OR
   (committed_start_seq IS NOT NULL AND committed_result_seq IS NOT NULL AND committed_start_seq>start_seq AND committed_result_seq>0))
);
CREATE INDEX linked_result_parent_competition ON owner_linked_competition_result_proof(coach_id,competition_id);
CREATE INDEX linked_result_parent_entry ON owner_linked_competition_result_proof(coach_id,entry_id);
CREATE INDEX linked_result_parent_client ON owner_linked_competition_result_proof(coach_id,client_id);

-- Isolated prototype, no installations or leases created by migration.
CREATE TABLE assistant_installation_proof (
   coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
   installation_id TEXT NOT NULL,
   session_id BIGINT REFERENCES coach_session(id) ON DELETE SET NULL,
   secret_hash BYTEA NOT NULL,
   capability TEXT NOT NULL,
   revoked BOOLEAN NOT NULL DEFAULT false,
   PRIMARY KEY(coach_id,installation_id),
   UNIQUE(session_id)
);
CREATE TABLE assistant_execution_epoch_proof (
   coach_id TEXT PRIMARY KEY REFERENCES coach(id) ON DELETE CASCADE,
   epoch BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE assistant_execution_lease_proof (
   coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
   command_id TEXT NOT NULL,
   installation_id TEXT NOT NULL,
   epoch BIGINT NOT NULL,
   acknowledged BOOLEAN NOT NULL DEFAULT false,
   PRIMARY KEY(coach_id,command_id),
   FOREIGN KEY(coach_id,installation_id) REFERENCES assistant_installation_proof(coach_id,installation_id)
);
CREATE UNIQUE INDEX assistant_execution_unresolved_proof
ON assistant_execution_lease_proof(coach_id) WHERE NOT acknowledged;

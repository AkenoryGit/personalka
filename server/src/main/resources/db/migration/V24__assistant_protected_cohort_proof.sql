-- Isolated owner-confirmed cohort, no existing data or grants modified.
CREATE TABLE owner_protected_cohort_proof (
 coach_id TEXT PRIMARY KEY REFERENCES coach(id) ON DELETE CASCADE,
 epoch TEXT NOT NULL,
 state TEXT NOT NULL CHECK(state IN ('PREPARING','ACTIVE','PAUSED')),
 selected_session_id BIGINT NOT NULL,
 selected_installation_id TEXT NOT NULL,
 selected_device_id TEXT NOT NULL,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 activated_at TIMESTAMPTZ,
 FOREIGN KEY(coach_id,selected_installation_id) REFERENCES assistant_installation_proof(coach_id,installation_id)
);
CREATE TABLE owner_protected_device_ready_proof (
 coach_id TEXT NOT NULL REFERENCES owner_protected_cohort_proof(coach_id) ON DELETE CASCADE,
 session_id BIGINT NOT NULL,
 installation_id TEXT NOT NULL,
 device_id TEXT NOT NULL,
 epoch TEXT NOT NULL,
 cursor BIGINT NOT NULL CHECK(cursor>=0),
 baseline_hash BYTEA NOT NULL CHECK(octet_length(baseline_hash)=32),
 report_id UUID NOT NULL,
 reported_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 PRIMARY KEY(coach_id,session_id),
 FOREIGN KEY(coach_id,installation_id) REFERENCES assistant_installation_proof(coach_id,installation_id)
);

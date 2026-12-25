-- Isolated lifecycle: pending report hash, exact live roster approval, credential binding; no grant/fence.
ALTER TABLE assistant_enrollment_request ADD COLUMN installation_id TEXT;
ALTER TABLE assistant_enrollment_request ADD COLUMN credential_hash BYTEA;
ALTER TABLE assistant_enrollment_request ADD COLUMN device_id TEXT;
ALTER TABLE assistant_enrollment_request ADD COLUMN reported_cursor BIGINT;
ALTER TABLE assistant_enrollment_request ADD COLUMN reported_at TIMESTAMPTZ;
ALTER TABLE assistant_enrollment_request ADD COLUMN report_id UUID;
ALTER TABLE assistant_enrollment_request ADD COLUMN approved_snapshot BYTEA;
ALTER TABLE assistant_enrollment_request ADD COLUMN approved_at TIMESTAMPTZ;
ALTER TABLE assistant_enrollment_request ADD COLUMN bound_at TIMESTAMPTZ;
ALTER TABLE assistant_enrollment_request ADD CONSTRAINT assistant_report_shape CHECK (
 (installation_id IS NULL AND credential_hash IS NULL AND device_id IS NULL AND reported_cursor IS NULL AND reported_at IS NULL AND report_id IS NULL) OR
 (installation_id IS NOT NULL AND credential_hash IS NOT NULL AND octet_length(credential_hash)=32 AND device_id IS NOT NULL AND reported_cursor IS NOT NULL AND reported_cursor>=0 AND reported_at IS NOT NULL AND report_id IS NOT NULL)
);
ALTER TABLE assistant_enrollment_request ADD CONSTRAINT assistant_approval_shape CHECK (
 (approved_snapshot IS NULL AND approved_at IS NULL) OR (approved_snapshot IS NOT NULL AND octet_length(approved_snapshot)=32 AND approved_at IS NOT NULL)
);
ALTER TABLE assistant_installation_proof ADD COLUMN device_id TEXT;
ALTER TABLE assistant_installation_proof ADD COLUMN request_id UUID;
ALTER TABLE assistant_installation_proof ADD COLUMN created_at TIMESTAMPTZ NOT NULL DEFAULT now();

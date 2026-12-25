-- Additive audit vocabulary only; old binaries still write/read their existing action values.
ALTER TABLE assistant_grant_audit DROP CONSTRAINT assistant_grant_audit_action_check;
ALTER TABLE assistant_grant_audit ADD CONSTRAINT assistant_grant_audit_action_check CHECK(action IN ('grant_enabled','grant_disabled','device_revoked','device_paired','device_logout','write_scopes_changed'));

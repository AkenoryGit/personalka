-- Additive retention metadata; never delete existing data or drop recovery evidence.
ALTER TABLE assistant_diary_wire_proof_intent ADD COLUMN payload_key_id TEXT;
ALTER TABLE assistant_diary_wire_proof_intent ADD COLUMN payload_retired_at BIGINT;
ALTER TABLE assistant_diary_wire_proof_intent ADD CONSTRAINT diary_payload_retired_shape CHECK (
    payload_retired_at IS NULL OR (payload_retired_at>0 AND state='ACKNOWLEDGED' AND receipt IS NOT NULL AND payload_nonce IS NULL AND payload_cipher IS NULL)
);
ALTER TABLE owner_protected_ordinary_receipt_proof ADD COLUMN local_ack_at BIGINT;
ALTER TABLE owner_protected_ordinary_receipt_proof ADD CONSTRAINT owner_ordinary_local_ack_positive CHECK(local_ack_at IS NULL OR local_ack_at>0);

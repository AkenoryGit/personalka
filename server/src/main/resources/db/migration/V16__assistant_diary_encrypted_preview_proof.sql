-- Isolated diary browser/encrypted-payload proof. Existing V15 plaintext rows were synthetic only.
ALTER TABLE assistant_diary_wire_proof_intent ALTER COLUMN fact DROP NOT NULL;
ALTER TABLE assistant_diary_wire_proof_intent ALTER COLUMN behavior DROP NOT NULL;
ALTER TABLE assistant_diary_wire_proof_intent ALTER COLUMN next_plan DROP NOT NULL;
ALTER TABLE assistant_diary_wire_proof_intent ADD COLUMN payload_nonce BYTEA;
ALTER TABLE assistant_diary_wire_proof_intent ADD COLUMN payload_cipher BYTEA;
ALTER TABLE assistant_diary_wire_proof_intent ADD COLUMN browser_hash BYTEA;
ALTER TABLE assistant_diary_wire_proof_intent ADD COLUMN preview_hash BYTEA;
ALTER TABLE assistant_diary_wire_proof_intent ADD CONSTRAINT diary_cipher_shape CHECK(
 (payload_nonce IS NULL AND payload_cipher IS NULL) OR
 (payload_nonce IS NOT NULL AND payload_cipher IS NOT NULL AND octet_length(payload_nonce)=12 AND octet_length(payload_cipher)>16 AND fact IS NULL AND behavior IS NULL AND next_plan IS NULL)
);
ALTER TABLE assistant_diary_wire_proof_intent ADD CONSTRAINT diary_browser_hash_shape CHECK(
 (browser_hash IS NULL AND preview_hash IS NULL) OR (browser_hash IS NOT NULL AND preview_hash IS NOT NULL AND octet_length(browser_hash)=32 AND octet_length(preview_hash)=32)
);
-- Legacy synthetic plaintext preserved by additive migration; new stage refuses to load unencrypted payload.

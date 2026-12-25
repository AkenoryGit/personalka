-- Isolated proof: target exists only when next plan is supplied; client pendingPlan fallback has no start.
ALTER TABLE assistant_diary_wire_proof_intent ADD COLUMN next_entity TEXT DEFAULT 'training';
ALTER TABLE assistant_diary_wire_proof_intent ALTER COLUMN next_id DROP NOT NULL;
ALTER TABLE assistant_diary_wire_proof_intent ALTER COLUMN next_seq DROP NOT NULL;
ALTER TABLE assistant_diary_wire_proof_intent ALTER COLUMN next_version DROP NOT NULL;
ALTER TABLE assistant_diary_wire_proof_intent ALTER COLUMN next_updated_at DROP NOT NULL;
ALTER TABLE assistant_diary_wire_proof_intent ALTER COLUMN next_start DROP NOT NULL;
ALTER TABLE assistant_diary_wire_proof_intent ADD CONSTRAINT diary_target_shape CHECK (
 (next_entity IS NULL AND next_id IS NULL AND next_seq IS NULL AND next_version IS NULL AND next_updated_at IS NULL AND next_start IS NULL) OR
 (next_entity IS NOT NULL AND next_entity IN ('training','client') AND next_id IS NOT NULL AND next_seq IS NOT NULL AND next_version IS NOT NULL AND next_updated_at IS NOT NULL
 AND ((next_entity='training' AND next_start IS NOT NULL) OR (next_entity='client' AND next_start IS NULL)))
);

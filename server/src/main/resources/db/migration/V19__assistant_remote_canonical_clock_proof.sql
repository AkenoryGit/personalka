-- Isolated proof: original immutable submitted stamps distinguish exact replay from changed payload.
ALTER TABLE assistant_move_write_intent ADD COLUMN submitted_updated_at BIGINT;
ALTER TABLE assistant_diary_wire_proof_intent ADD COLUMN submitted_stamps JSONB;

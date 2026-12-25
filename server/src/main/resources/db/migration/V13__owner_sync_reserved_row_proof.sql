-- Test-only reservation proof; empty in ordinary server composition. No real activation/UI.
CREATE TABLE owner_sync_reserved_row (
    coach_id TEXT NOT NULL REFERENCES owner_sync_fence(coach_id) ON DELETE CASCADE,
    epoch TEXT NOT NULL,
    entity TEXT NOT NULL CHECK(entity='training'),
    row_id TEXT NOT NULL,
    PRIMARY KEY(coach_id,epoch,entity,row_id)
);

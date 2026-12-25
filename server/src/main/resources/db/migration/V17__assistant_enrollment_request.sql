-- Isolated prototype: requests are not grants or sync fences; no rows on migration.
CREATE TABLE assistant_enrollment_request (
    coach_id TEXT NOT NULL REFERENCES coach(id) ON DELETE CASCADE,
    session_id BIGINT NOT NULL REFERENCES coach_session(id) ON DELETE CASCADE,
    requested_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (coach_id, session_id)
);

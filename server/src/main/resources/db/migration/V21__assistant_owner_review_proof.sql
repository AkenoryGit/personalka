-- Isolated pending request identity and owner review; not a grant or sync fence.
ALTER TABLE assistant_enrollment_request ADD COLUMN request_id UUID NOT NULL DEFAULT gen_random_uuid();
ALTER TABLE assistant_enrollment_request ADD COLUMN reviewed_at TIMESTAMPTZ;
CREATE UNIQUE INDEX assistant_enrollment_request_id ON assistant_enrollment_request(request_id);

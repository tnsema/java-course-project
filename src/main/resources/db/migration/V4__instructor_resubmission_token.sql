ALTER TABLE instructor_applications
    ADD COLUMN applicant_token_hash VARCHAR(64);

UPDATE instructor_applications
SET applicant_token_hash = encode(sha256(public_id::text::bytea), 'hex')
WHERE applicant_token_hash IS NULL;

ALTER TABLE instructor_applications
    ALTER COLUMN applicant_token_hash SET NOT NULL;

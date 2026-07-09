ALTER TABLE users
    ADD COLUMN temporary_password_expires_at TIMESTAMP;

ALTER TABLE instructor_applications
    ADD COLUMN applicant_token_expires_at TIMESTAMP;

UPDATE instructor_applications
SET applicant_token_expires_at = updated_at + INTERVAL '72 hours'
WHERE applicant_token_hash IS NOT NULL;

ALTER TABLE instructor_applications
    ALTER COLUMN applicant_token_hash DROP NOT NULL;

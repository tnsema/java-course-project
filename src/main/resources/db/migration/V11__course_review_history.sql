CREATE TABLE IF NOT EXISTS course_reviews (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL UNIQUE,
    course_id BIGINT NOT NULL REFERENCES courses(id),
    reviewer_id BIGINT NOT NULL REFERENCES users(id),
    decision VARCHAR(40) NOT NULL,
    comments VARCHAR(4000) NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_course_reviews_course ON course_reviews(course_id, created_at);

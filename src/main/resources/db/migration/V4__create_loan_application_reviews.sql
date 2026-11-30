CREATE TABLE loan_application_reviews (
    id BIGSERIAL PRIMARY KEY,
    loan_application_id BIGINT NOT NULL REFERENCES loan_applications(id),
    reviewer_user_id BIGINT NOT NULL REFERENCES users(id),
    action VARCHAR(30) NOT NULL,
    previous_status VARCHAR(30) NOT NULL,
    new_status VARCHAR(30) NOT NULL,
    notes VARCHAR(2000) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_reviews_application_created
    ON loan_application_reviews (loan_application_id, created_at);
CREATE INDEX idx_reviews_reviewer
    ON loan_application_reviews (reviewer_user_id);

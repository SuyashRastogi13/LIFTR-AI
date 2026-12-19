-- Ideas and feedback sent from the site. Admins read them with the sender's email.
CREATE TABLE suggestions (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    category   VARCHAR(20)   NOT NULL,
    message    VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_suggestions_created ON suggestions (created_at DESC);
CREATE INDEX idx_suggestions_user ON suggestions (user_id, created_at DESC);

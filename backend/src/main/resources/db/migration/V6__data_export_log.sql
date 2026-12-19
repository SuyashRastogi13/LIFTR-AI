-- Remembers who has already been emailed their data export, so a restart
-- (or the free server waking up again) never sends it twice.
CREATE TABLE data_export_log (
    user_id BIGINT      PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    sent_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Monthly data PDF by email is opt-in.
-- NULL = not asked yet, TRUE = wants it, FALSE = said no.
ALTER TABLE users ADD COLUMN monthly_export BOOLEAN;

-- The one-off export log from V6 is replaced by one row per user per month.
DROP TABLE IF EXISTS data_export_log;
CREATE TABLE monthly_export_log (
    user_id BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    period  CHAR(7)     NOT NULL, -- e.g. 2026-12
    sent_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, period)
);

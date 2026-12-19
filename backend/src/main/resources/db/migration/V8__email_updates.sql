-- Master switch for non-essential emails (monthly PDF and any future updates).
-- Password reset emails are always sent, because the user asked for them.
ALTER TABLE users ADD COLUMN email_updates BOOLEAN NOT NULL DEFAULT TRUE;

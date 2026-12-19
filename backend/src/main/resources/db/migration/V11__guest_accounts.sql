-- Guest mode: a temporary account with sample data. guest_expires_at is set
-- only for guests; an hourly job deletes guests (and, by cascade, their data)
-- once it passes. Saving the account clears it, so nothing is lost.
ALTER TABLE users ADD COLUMN guest_expires_at TIMESTAMPTZ;
CREATE INDEX idx_users_guest_expires ON users (guest_expires_at) WHERE guest_expires_at IS NOT NULL;

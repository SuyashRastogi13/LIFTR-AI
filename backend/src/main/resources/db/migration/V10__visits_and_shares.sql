-- Visitor stats without cookies or a paid service. Page views are counted per
-- day and page. A visitor is a one-way hash of (day, IP, browser, secret), so the
-- same person counts once a day, can't be followed across days, and the IP
-- itself is never stored.
CREATE TABLE page_views (
    day   DATE        NOT NULL,
    path  VARCHAR(60) NOT NULL,
    views INTEGER     NOT NULL DEFAULT 0,
    PRIMARY KEY (day, path)
);

CREATE TABLE daily_visitors (
    day          DATE     NOT NULL,
    visitor_hash CHAR(32) NOT NULL,
    PRIMARY KEY (day, visitor_hash)
);

-- "Share my progress": a snapshot of the user's numbers at the moment they
-- shared, behind a random link. Deleting the share (or the account) removes it.
CREATE TABLE progress_shares (
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    slug           VARCHAR(16)  NOT NULL UNIQUE,
    display_name   VARCHAR(60),
    level          INTEGER      NOT NULL,
    level_title    VARCHAR(40)  NOT NULL,
    xp             BIGINT       NOT NULL,
    level_xp       BIGINT       NOT NULL,
    level_span     BIGINT       NOT NULL,
    day_streak     INTEGER      NOT NULL,
    best_streak    INTEGER      NOT NULL,
    workouts       INTEGER      NOT NULL,
    records        INTEGER      NOT NULL,
    badges_earned  INTEGER      NOT NULL,
    badges_total   INTEGER      NOT NULL,
    views          INTEGER      NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ  NOT NULL
);
CREATE INDEX idx_progress_shares_user ON progress_shares (user_id, created_at DESC);

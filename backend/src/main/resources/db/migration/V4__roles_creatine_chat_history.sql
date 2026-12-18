-- v1.1 features: user roles, creatine-aware water goal, saved AI coach chats.

-- USER or ADMIN. Admins manage the shared food catalogue and see user stats.
ALTER TABLE users ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'USER';

-- Used to suggest a higher daily water goal; the goal itself stays the user's choice.
ALTER TABLE user_profiles ADD COLUMN takes_creatine BOOLEAN NOT NULL DEFAULT FALSE;

-- One row per saved coach conversation, owned by a user.
CREATE TABLE ai_conversations (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title      VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_ai_conversations_user ON ai_conversations (user_id, updated_at DESC);

-- Messages in a conversation, in order. role = USER or COACH.
CREATE TABLE ai_messages (
    id              BIGSERIAL PRIMARY KEY,
    conversation_id BIGINT        NOT NULL REFERENCES ai_conversations (id) ON DELETE CASCADE,
    role            VARCHAR(10)   NOT NULL,
    content         VARCHAR(8000) NOT NULL,
    source          VARCHAR(20),
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_ai_messages_conversation ON ai_messages (conversation_id, id);

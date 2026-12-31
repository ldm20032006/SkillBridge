-- SkillBridge MVP 1.0 - Auth Sessions & Default Roles (T05 / FR-AUTH-001..003)

CREATE TABLE IF NOT EXISTS refresh_tokens (
    token_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    token_hash   VARCHAR(64) NOT NULL UNIQUE,
    device_token VARCHAR(512),
    expires_at   TIMESTAMPTZ NOT NULL,
    revoked_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_active
    ON refresh_tokens (user_id, expires_at)
    WHERE revoked_at IS NULL;

-- Seed default MVP roles (idempotent)
INSERT INTO roles (code, name, description)
VALUES
    ('USER', 'Registered User', 'Người dùng đã đăng ký (Learner / Mentor tùy direction)'),
    ('ADMIN', 'Administrator', 'Quản trị viên xử lý nghiệp vụ và Dispute')
ON CONFLICT (code) DO NOTHING;

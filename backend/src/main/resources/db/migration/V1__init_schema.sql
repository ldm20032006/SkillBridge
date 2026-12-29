-- SkillBridge MVP 1.0 - Initial Schema (SRS-SKILLBRIDGE-001 Section 7)
-- Covers all 24 core domain entities and relational constraints.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Auth & RBAC (User, Role, Permission, UserRole, RolePermission)
CREATE TABLE IF NOT EXISTS users (
    user_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email          VARCHAR(255) NOT NULL UNIQUE,
    username       VARCHAR(64) UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    status         VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISABLED', 'PENDING_VERIFICATION')),
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS roles (
    role_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code        VARCHAR(64) NOT NULL UNIQUE,
    name        VARCHAR(128) NOT NULL,
    description TEXT
);

CREATE TABLE IF NOT EXISTS permissions (
    permission_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code          VARCHAR(128) NOT NULL UNIQUE,
    description   TEXT
);

CREATE TABLE IF NOT EXISTS role_permissions (
    role_id       UUID NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    permission_id UUID NOT NULL REFERENCES permissions(permission_id) ON DELETE CASCADE,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id     UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    role_id     UUID NOT NULL REFERENCES roles(role_id) ON DELETE CASCADE,
    assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, role_id)
);

-- 2. User Profile
CREATE TABLE IF NOT EXISTS user_profiles (
    profile_id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID NOT NULL UNIQUE REFERENCES users(user_id) ON DELETE CASCADE,
    display_name VARCHAR(120) NOT NULL,
    bio          TEXT,
    avatar_ref   VARCHAR(512),
    visibility   VARCHAR(32) NOT NULL DEFAULT 'PUBLIC' CHECK (visibility IN ('PUBLIC', 'PRIVATE')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 3. Skill Management (SkillCategory, Skill, UserSkill)
CREATE TABLE IF NOT EXISTS skill_categories (
    category_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    status      VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS skills (
    skill_id    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id UUID REFERENCES skill_categories(category_id) ON DELETE SET NULL,
    name        VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    status      VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS user_skills (
    user_skill_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    skill_id      UUID NOT NULL REFERENCES skills(skill_id) ON DELETE RESTRICT,
    intent        VARCHAR(16) NOT NULL CHECK (intent IN ('LEARN', 'TEACH')),
    level         VARCHAR(32) NOT NULL,
    description   TEXT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, skill_id, intent)
);

-- 4. Mentor Marketplace
CREATE TABLE IF NOT EXISTS mentor_profiles (
    mentor_profile_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID NOT NULL UNIQUE REFERENCES users(user_id) ON DELETE CASCADE,
    experience        TEXT,
    teaching_modes    VARCHAR(255),
    status            VARCHAR(32) NOT NULL DEFAULT 'HIDDEN' CHECK (status IN ('PUBLIC', 'HIDDEN', 'INACTIVE')),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 5. Invitation & Negotiation (Invitation, ProposalVersion, ProposalConfirmation)
CREATE TABLE IF NOT EXISTS invitations (
    invitation_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    inviter_id        UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    invitee_id        UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    status            VARCHAR(32) NOT NULL DEFAULT 'PENDING'
                      CHECK (status IN ('PENDING', 'NEGOTIATING', 'REJECTED', 'EXPIRED', 'WITHDRAWN', 'EXCHANGE_CREATED')),
    response_deadline TIMESTAMPTZ NOT NULL,
    withdrawn_by      UUID REFERENCES users(user_id),
    withdrawn_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (inviter_id <> invitee_id)
);

CREATE TABLE IF NOT EXISTS proposal_versions (
    proposal_version_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invitation_id       UUID NOT NULL REFERENCES invitations(invitation_id) ON DELETE CASCADE,
    version_no          INTEGER NOT NULL CHECK (version_no > 0),
    proposal_payload    JSONB NOT NULL,
    created_by          UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (invitation_id, version_no)
);

CREATE TABLE IF NOT EXISTS proposal_confirmations (
    confirmation_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    proposal_version_id UUID NOT NULL REFERENCES proposal_versions(proposal_version_id) ON DELETE CASCADE,
    user_id             UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    confirmed_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (proposal_version_id, user_id)
);

-- 6. Skill Exchange & Directions
CREATE TABLE IF NOT EXISTS skill_exchanges (
    exchange_id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invitation_id            UUID NOT NULL UNIQUE REFERENCES invitations(invitation_id) ON DELETE RESTRICT,
    final_proposal_version_id UUID NOT NULL REFERENCES proposal_versions(proposal_version_id) ON DELETE RESTRICT,
    status                   VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
                             CHECK (status IN ('ACTIVE', 'PENDING_TERMINATION', 'TERMINATED')),
    termination_requested_by UUID REFERENCES users(user_id),
    termination_reason       TEXT,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    terminated_at            TIMESTAMPTZ,
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS exchange_directions (
    direction_id    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    exchange_id     UUID NOT NULL REFERENCES skill_exchanges(exchange_id) ON DELETE CASCADE,
    teacher_id      UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    learner_id      UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    teach_skill_id  UUID NOT NULL REFERENCES skills(skill_id) ON DELETE RESTRICT,
    learn_skill_id  UUID REFERENCES skills(skill_id) ON DELETE RESTRICT,
    progress_status VARCHAR(32) NOT NULL DEFAULT 'IN_PROGRESS'
                    CHECK (progress_status IN ('IN_PROGRESS', 'COMPLETED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (teacher_id <> learner_id)
);

-- 7. Booking & Completion
CREATE TABLE IF NOT EXISTS bookings (
    booking_id    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    direction_id  UUID NOT NULL REFERENCES exchange_directions(direction_id) ON DELETE RESTRICT,
    learner_id    UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    mentor_id     UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    status        VARCHAR(32) NOT NULL DEFAULT 'PENDING'
                  CHECK (status IN ('PENDING', 'CONFIRMED', 'REJECTED', 'CANCELLED', 'IN_PROGRESS', 'AWAITING_COMPLETION', 'COMPLETED', 'DISPUTED')),
    start_at      TIMESTAMPTZ NOT NULL,
    end_at        TIMESTAMPTZ NOT NULL,
    notes         TEXT,
    cancelled_by  UUID REFERENCES users(user_id),
    cancel_reason TEXT,
    cancelled_at  TIMESTAMPTZ,
    created_by    UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CHECK (end_at > start_at)
);

CREATE TABLE IF NOT EXISTS booking_completions (
    completion_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id    UUID NOT NULL REFERENCES bookings(booking_id) ON DELETE CASCADE,
    confirmer_id  UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    confirmed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (booking_id, confirmer_id)
);

-- 8. Dispute & Evidence
CREATE TABLE IF NOT EXISTS disputes (
    dispute_id  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id  UUID NOT NULL REFERENCES bookings(booking_id) ON DELETE RESTRICT,
    reporter_id UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    content     TEXT NOT NULL,
    status      VARCHAR(32) NOT NULL DEFAULT 'OPEN'
                CHECK (status IN ('OPEN', 'UNDER_REVIEW', 'RESOLVED')),
    resolution  TEXT,
    resolved_by UUID REFERENCES users(user_id),
    resolved_at TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS dispute_evidences (
    evidence_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    dispute_id  UUID NOT NULL REFERENCES disputes(dispute_id) ON DELETE CASCADE,
    uploader_id UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    file_ref    VARCHAR(512) NOT NULL,
    mime_type   VARCHAR(128),
    file_size   BIGINT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. Review & Rating
CREATE TABLE IF NOT EXISTS reviews (
    review_id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    booking_id  UUID NOT NULL REFERENCES bookings(booking_id) ON DELETE RESTRICT,
    reviewer_id UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    reviewee_id UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    rating      SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment     TEXT,
    is_hidden   BOOLEAN NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (booking_id, reviewer_id),
    CHECK (reviewer_id <> reviewee_id)
);

-- 10. Chat (Conversation, Message, MessageAttachment)
CREATE TABLE IF NOT EXISTS conversations (
    conversation_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invitation_id   UUID NOT NULL UNIQUE REFERENCES invitations(invitation_id) ON DELETE RESTRICT,
    exchange_id     UUID UNIQUE REFERENCES skill_exchanges(exchange_id) ON DELETE RESTRICT,
    status          VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
                    CHECK (status IN ('ACTIVE', 'READ_ONLY', 'CLOSED')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS messages (
    message_id      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    conversation_id UUID NOT NULL REFERENCES conversations(conversation_id) ON DELETE CASCADE,
    sender_id       UUID NOT NULL REFERENCES users(user_id) ON DELETE RESTRICT,
    body            TEXT,
    status          VARCHAR(16) NOT NULL DEFAULT 'SENT' CHECK (status IN ('SENT', 'DELIVERED', 'READ')),
    recalled_at     TIMESTAMPTZ,
    recalled_by     UUID REFERENCES users(user_id),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS message_attachments (
    attachment_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    message_id        UUID NOT NULL REFERENCES messages(message_id) ON DELETE CASCADE,
    file_ref          VARCHAR(512) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    mime_type         VARCHAR(128) NOT NULL,
    file_size         BIGINT NOT NULL CHECK (file_size > 0),
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 11. Notifications (Notification, NotificationGroup, PushDevice, UserNotificationPreference)
CREATE TABLE IF NOT EXISTS notifications (
    notification_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_id    UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    event_key       VARCHAR(128) NOT NULL,
    type            VARCHAR(64) NOT NULL,
    title           VARCHAR(255) NOT NULL,
    body            TEXT,
    target_type     VARCHAR(64),
    target_id       VARCHAR(128),
    read_at         TIMESTAMPTZ,
    deleted_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (recipient_id, event_key)
);

CREATE TABLE IF NOT EXISTS notification_groups (
    group_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_id    UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    conversation_id UUID NOT NULL REFERENCES conversations(conversation_id) ON DELETE CASCADE,
    sender_id       UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    unread_count    INTEGER NOT NULL DEFAULT 1 CHECK (unread_count >= 0),
    last_message_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    read_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS push_devices (
    push_device_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    token_ref      VARCHAR(512) NOT NULL,
    platform       VARCHAR(32),
    registered_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_seen_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, token_ref)
);

CREATE TABLE IF NOT EXISTS user_notification_preferences (
    user_id      UUID PRIMARY KEY REFERENCES users(user_id) ON DELETE CASCADE,
    push_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 12. Audit Log
CREATE TABLE IF NOT EXISTS audit_logs (
    audit_id    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id    UUID REFERENCES users(user_id) ON DELETE SET NULL,
    action      VARCHAR(100) NOT NULL,
    target_type VARCHAR(64) NOT NULL,
    target_id   VARCHAR(128),
    metadata    JSONB,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Indexes for common queries & concurrency checks
CREATE INDEX IF NOT EXISTS idx_user_skills_user_intent ON user_skills (user_id, intent);
CREATE INDEX IF NOT EXISTS idx_invitations_invitee_status ON invitations (invitee_id, status);
CREATE INDEX IF NOT EXISTS idx_bookings_mentor_time ON bookings (mentor_id, start_at, end_at) WHERE status = 'CONFIRMED';
CREATE INDEX IF NOT EXISTS idx_bookings_learner_time ON bookings (learner_id, start_at, end_at) WHERE status = 'CONFIRMED';
CREATE INDEX IF NOT EXISTS idx_messages_conversation_created ON messages (conversation_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_notifications_recipient_created ON notifications (recipient_id, created_at DESC) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_audit_logs_actor_occurred ON audit_logs (actor_id, occurred_at DESC);

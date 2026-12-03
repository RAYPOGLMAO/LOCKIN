-- LOCKIN PostgreSQL schema
-- Run with: psql -U lockin -d lockin -f docs/database/schema.sql
--
-- The script is idempotent: it creates missing tables and adds new columns to
-- tables created by earlier versions of the project.

-- ---------------------------------------------------------------------------
-- Users and authentication
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS app_user (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    email           VARCHAR(120) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Migration from the first schema version, which stored opaque tokens directly
-- on the user row and had no updated_at column.
ALTER TABLE app_user ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE TABLE IF NOT EXISTS refresh_token (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64)  NOT NULL UNIQUE,
    expires_at  TIMESTAMP    NOT NULL,
    revoked_at  TIMESTAMP,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_refresh_token_user ON refresh_token (user_id);
CREATE INDEX IF NOT EXISTS idx_refresh_token_expires ON refresh_token (expires_at);

-- ---------------------------------------------------------------------------
-- Habits and habit logs
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS habit (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    name             VARCHAR(100)  NOT NULL,
    description      TEXT,
    category         VARCHAR(50),
    habit_type       VARCHAR(20)   NOT NULL DEFAULT 'BUILD',
    target_value     NUMERIC(10,2),
    target_unit      VARCHAR(30),
    target_frequency VARCHAR(20)   NOT NULL DEFAULT 'DAILY',
    start_date       DATE          NOT NULL DEFAULT CURRENT_DATE,
    status           VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    completed        BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_habit_type CHECK (habit_type IN ('BUILD', 'REDUCE', 'QUIT')),
    CONSTRAINT chk_habit_frequency CHECK (target_frequency IN ('DAILY', 'WEEKLY', 'MONTHLY')),
    CONSTRAINT chk_habit_status CHECK (status IN ('ACTIVE', 'PAUSED', 'COMPLETED', 'ARCHIVED')),
    CONSTRAINT chk_habit_target CHECK (target_value IS NULL OR target_value > 0)
);

-- Columns added after the first version of the schema.
ALTER TABLE habit ADD COLUMN IF NOT EXISTS category VARCHAR(50);
ALTER TABLE habit ADD COLUMN IF NOT EXISTS habit_type VARCHAR(20) NOT NULL DEFAULT 'BUILD';
ALTER TABLE habit ADD COLUMN IF NOT EXISTS target_value NUMERIC(10,2);
ALTER TABLE habit ADD COLUMN IF NOT EXISTS target_unit VARCHAR(30);
ALTER TABLE habit ADD COLUMN IF NOT EXISTS target_frequency VARCHAR(20) NOT NULL DEFAULT 'DAILY';
ALTER TABLE habit ADD COLUMN IF NOT EXISTS start_date DATE NOT NULL DEFAULT CURRENT_DATE;
ALTER TABLE habit ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE habit ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_habit_user_id ON habit (user_id);
CREATE INDEX IF NOT EXISTS idx_habit_user_status ON habit (user_id, status);

CREATE TABLE IF NOT EXISTS habit_log (
    id          BIGSERIAL PRIMARY KEY,
    habit_id    BIGINT        NOT NULL REFERENCES habit(id) ON DELETE CASCADE,
    log_date    DATE          NOT NULL,
    status      VARCHAR(20)   NOT NULL DEFAULT 'COMPLETED',
    quantity    NUMERIC(10,2),
    notes       TEXT,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_habit_log_date UNIQUE (habit_id, log_date),
    CONSTRAINT chk_habit_log_status CHECK (status IN ('COMPLETED', 'FAILED', 'SKIPPED', 'PARTIAL')),
    CONSTRAINT chk_habit_log_quantity CHECK (quantity IS NULL OR quantity >= 0)
);

CREATE INDEX IF NOT EXISTS idx_habit_log_habit_date ON habit_log (habit_id, log_date);

-- ---------------------------------------------------------------------------
-- Goals
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS goal (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT        NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    habit_id         BIGINT        REFERENCES habit(id) ON DELETE SET NULL,
    title            VARCHAR(150)  NOT NULL,
    description      TEXT,
    deadline         DATE,
    status           VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    progress_percent INTEGER       NOT NULL DEFAULT 0,
    created_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_goal_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED', 'PAUSED')),
    CONSTRAINT chk_goal_progress CHECK (progress_percent BETWEEN 0 AND 100)
);

CREATE INDEX IF NOT EXISTS idx_goal_user ON goal (user_id);
CREATE INDEX IF NOT EXISTS idx_goal_habit ON goal (habit_id);

-- ---------------------------------------------------------------------------
-- Improvement programs
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS program (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(150) NOT NULL,
    description   TEXT,
    duration_days INTEGER      NOT NULL,
    creator_id    BIGINT       NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_program_duration CHECK (duration_days > 0)
);

CREATE INDEX IF NOT EXISTS idx_program_creator ON program (creator_id);

CREATE TABLE IF NOT EXISTS program_task (
    id          BIGSERIAL PRIMARY KEY,
    program_id  BIGINT       NOT NULL REFERENCES program(id) ON DELETE CASCADE,
    title       VARCHAR(150) NOT NULL,
    description TEXT,
    day_number  INTEGER      NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_program_task_day CHECK (day_number >= 1)
);

CREATE INDEX IF NOT EXISTS idx_program_task_program ON program_task (program_id);

CREATE TABLE IF NOT EXISTS program_enrollment (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    program_id  BIGINT      NOT NULL REFERENCES program(id) ON DELETE CASCADE,
    start_date  DATE        NOT NULL DEFAULT CURRENT_DATE,
    end_date    DATE,
    status      VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_program_enrollment UNIQUE (user_id, program_id),
    CONSTRAINT chk_enrollment_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_enrollment_user ON program_enrollment (user_id);
CREATE INDEX IF NOT EXISTS idx_enrollment_program ON program_enrollment (program_id);

CREATE TABLE IF NOT EXISTS enrollment_task_completion (
    id            BIGSERIAL PRIMARY KEY,
    enrollment_id BIGINT    NOT NULL REFERENCES program_enrollment(id) ON DELETE CASCADE,
    task_id       BIGINT    NOT NULL REFERENCES program_task(id) ON DELETE CASCADE,
    completed_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_enrollment_task UNIQUE (enrollment_id, task_id)
);

CREATE INDEX IF NOT EXISTS idx_enrollment_task_enrollment ON enrollment_task_completion (enrollment_id);

-- ---------------------------------------------------------------------------
-- Digital restriction configuration
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS block_rule (
    id                     BIGSERIAL PRIMARY KEY,
    user_id                BIGINT       NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    application_identifier VARCHAR(255) NOT NULL,
    restriction_type       VARCHAR(20)  NOT NULL,
    daily_limit_minutes    INTEGER,
    enabled                BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_restriction_type CHECK (restriction_type IN ('SCHEDULED', 'DAILY_LIMIT', 'FOCUS', 'STRICT')),
    CONSTRAINT chk_daily_limit CHECK (daily_limit_minutes IS NULL OR daily_limit_minutes >= 0)
);

CREATE INDEX IF NOT EXISTS idx_block_rule_user ON block_rule (user_id);

CREATE TABLE IF NOT EXISTS block_schedule (
    id            BIGSERIAL PRIMARY KEY,
    block_rule_id BIGINT      NOT NULL REFERENCES block_rule(id) ON DELETE CASCADE,
    start_time    TIME        NOT NULL,
    end_time      TIME        NOT NULL,
    days_of_week  VARCHAR(40) NOT NULL,
    enabled       BOOLEAN     NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_days_of_week CHECK (days_of_week ~ '^(MON|TUE|WED|THU|FRI|SAT|SUN)(,(MON|TUE|WED|THU|FRI|SAT|SUN))*$')
);

CREATE INDEX IF NOT EXISTS idx_block_schedule_rule ON block_schedule (block_rule_id);

-- ---------------------------------------------------------------------------
-- Focus sessions
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS focus_session (
    id               BIGSERIAL PRIMARY KEY,
    user_id          BIGINT      NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    start_time       TIMESTAMP   NOT NULL,
    end_time         TIMESTAMP,
    duration_seconds INTEGER,
    status           VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_focus_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT chk_focus_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0)
);

CREATE INDEX IF NOT EXISTS idx_focus_user_start ON focus_session (user_id, start_time);

-- ---------------------------------------------------------------------------
-- Application usage records reported by the Android client
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS usage_record (
    id                     BIGSERIAL PRIMARY KEY,
    user_id                BIGINT       NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    application_identifier VARCHAR(255) NOT NULL,
    usage_date             DATE         NOT NULL,
    usage_duration_seconds INTEGER      NOT NULL,
    created_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_usage_duration CHECK (usage_duration_seconds >= 0)
);

CREATE INDEX IF NOT EXISTS idx_usage_user_date ON usage_record (user_id, usage_date);
CREATE INDEX IF NOT EXISTS idx_usage_user_app ON usage_record (user_id, application_identifier);

-- ---------------------------------------------------------------------------
-- Urge journal
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS urge_log (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    habit_id   BIGINT       REFERENCES habit(id) ON DELETE SET NULL,
    trigger    VARCHAR(100),
    intensity  INTEGER      NOT NULL,
    mood       VARCHAR(50),
    notes      TEXT,
    outcome    VARCHAR(50),
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_urge_intensity CHECK (intensity BETWEEN 1 AND 10)
);

CREATE INDEX IF NOT EXISTS idx_urge_user ON urge_log (user_id);
CREATE INDEX IF NOT EXISTS idx_urge_habit ON urge_log (habit_id);

-- ---------------------------------------------------------------------------
-- Notifications
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS notification_preference (
    user_id           BIGINT    PRIMARY KEY REFERENCES app_user(id) ON DELETE CASCADE,
    habit_reminders   BOOLEAN   NOT NULL DEFAULT TRUE,
    focus_reminders   BOOLEAN   NOT NULL DEFAULT TRUE,
    program_reminders BOOLEAN   NOT NULL DEFAULT TRUE,
    updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS notification (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT      NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    type         VARCHAR(30) NOT NULL,
    message      TEXT        NOT NULL,
    scheduled_at TIMESTAMP,
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_notification_status CHECK (status IN ('PENDING', 'SENT', 'CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_notification_user ON notification (user_id, scheduled_at);

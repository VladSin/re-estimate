CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE app_users (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email          VARCHAR(320) NOT NULL UNIQUE,
    password_hash  VARCHAR(255) NOT NULL,
    display_name   VARCHAR(160) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE refresh_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_refresh_tokens_user ON refresh_tokens(user_id);

CREATE TABLE email_verification_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE projects (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id UUID NOT NULL REFERENCES app_users(id),
    name          VARCHAR(160) NOT NULL,
    description   VARCHAR(500),
    currency      VARCHAR(3) NOT NULL DEFAULT 'BYN',
    budget_amount NUMERIC(14, 2),
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_projects_owner ON projects(owner_user_id, created_at DESC);

CREATE TABLE project_memberships (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    user_id    UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    role       VARCHAR(30) NOT NULL DEFAULT 'OWNER',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(project_id, user_id));

CREATE TABLE work_categories (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id    UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    name          VARCHAR(120) NOT NULL,
    display_order INT NOT NULL DEFAULT 0
);

CREATE TABLE works (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id     UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    category_id    UUID REFERENCES work_categories(id) ON DELETE SET NULL,
    name           VARCHAR(180) NOT NULL,
    description    VARCHAR(1000),
    status         VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    planned_amount NUMERIC(14, 2),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_works_project ON works(project_id);

CREATE TABLE planned_works (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id     UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    work_id        UUID NOT NULL REFERENCES works(id) ON DELETE CASCADE,
    planned_amount NUMERIC(14, 2) NOT NULL CHECK(planned_amount >= 0),
    selected       BOOLEAN NOT NULL DEFAULT FALSE, UNIQUE(project_id, work_id));

CREATE TABLE expenses (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id   UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    created_by   UUID NOT NULL REFERENCES app_users(id),
    work_id      UUID REFERENCES works(id) ON DELETE SET NULL,
    type         VARCHAR(20) NOT NULL CHECK(type IN ('MATERIAL', 'WORK', 'OTHER')),
    title        VARCHAR(180) NOT NULL,
    amount       NUMERIC(14, 2) NOT NULL CHECK(amount > 0),
    currency     VARCHAR(3) NOT NULL DEFAULT 'BYN',
    expense_date DATE NOT NULL,
    comment      VARCHAR(1000),
    status       VARCHAR(20) NOT NULL DEFAULT 'CONFIRMED',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_expenses_project_date ON expenses(project_id, expense_date DESC);

CREATE TABLE expense_allocations (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    expense_id UUID NOT NULL REFERENCES expenses(id) ON DELETE CASCADE,
    work_id    UUID NOT NULL REFERENCES works(id),
    amount     NUMERIC(14, 2) NOT NULL CHECK(amount > 0)
);

CREATE TABLE receipts (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id        UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    uploaded_by       UUID NOT NULL REFERENCES app_users(id),
    storage_key       VARCHAR(100) NOT NULL UNIQUE,
    original_filename VARCHAR(180) NOT NULL,
    content_type      VARCHAR(100) NOT NULL,
    file_size         BIGINT NOT NULL CHECK(file_size > 0),
    sha256            VARCHAR(64) NOT NULL,
    merchant          VARCHAR(180),
    receipt_date      DATE,
    receipt_number    VARCHAR(100),
    total_amount      NUMERIC(14, 2),
    status            VARCHAR(24) NOT NULL DEFAULT 'UPLOADED',
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_receipts_project ON receipts(project_id, created_at DESC);

CREATE TABLE receipt_items (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    receipt_id         UUID NOT NULL REFERENCES receipts(id) ON DELETE CASCADE,
    description        VARCHAR(240) NOT NULL,
    quantity           NUMERIC(12, 3),
    unit_price         NUMERIC(14, 2),
    line_total         NUMERIC(14, 2),
    suggested_category VARCHAR(40),
    confidence         NUMERIC(5, 4)
);

CREATE TABLE legal_documents (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    document_type  VARCHAR(40) NOT NULL,
    version        VARCHAR(30) NOT NULL,
    content_sha256 VARCHAR(64) NOT NULL,
    active         BOOLEAN NOT NULL DEFAULT FALSE,
    published_at   TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(document_type, version));

CREATE TABLE user_consents (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id           UUID NOT NULL REFERENCES app_users(id),
    legal_document_id UUID NOT NULL REFERENCES legal_documents(id),
    consent_type      VARCHAR(40) NOT NULL,
    granted           BOOLEAN NOT NULL,
    recorded_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    ip_hash           VARCHAR(64),
    user_agent        VARCHAR(500)
);

CREATE INDEX ix_consents_user ON user_consents(user_id, recorded_at DESC);

CREATE TABLE audit_events (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id  UUID REFERENCES app_users(id),
    aggregate_type VARCHAR(60) NOT NULL,
    aggregate_id   UUID NOT NULL,
    action         VARCHAR(80) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_audit_aggregate ON audit_events(aggregate_type, aggregate_id, created_at DESC);

CREATE TABLE estimates (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id    UUID NOT NULL UNIQUE REFERENCES projects(id) ON DELETE CASCADE,
    status        VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    planned_total NUMERIC(14, 2) NOT NULL DEFAULT 0,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE estimate_items (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    estimate_id    UUID NOT NULL REFERENCES estimates(id) ON DELETE CASCADE,
    work_id        UUID NOT NULL REFERENCES works(id) ON DELETE CASCADE,
    title          VARCHAR(180) NOT NULL,
    planned_amount NUMERIC(14, 2) NOT NULL CHECK(planned_amount >= 0),
    selected       BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE budget_snapshots (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id    UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    budget_amount NUMERIC(14, 2) NOT NULL,
    spent_amount  NUMERIC(14, 2) NOT NULL,
    captured_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE subscription_plans (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code          VARCHAR(40) NOT NULL UNIQUE,
    name          VARCHAR(100) NOT NULL,
    monthly_price NUMERIC(14, 2),
    active        BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE subscriptions (
    id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id   UUID NOT NULL REFERENCES app_users(id),
    plan_id   UUID NOT NULL REFERENCES subscription_plans(id),
    status    VARCHAR(20) NOT NULL DEFAULT 'FREE',
    starts_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ends_at   TIMESTAMPTZ
);

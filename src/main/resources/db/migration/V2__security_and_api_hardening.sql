-- Refresh token families for atomic rotation and reuse detection.
ALTER TABLE refresh_tokens ADD COLUMN family_id UUID;

UPDATE refresh_tokens SET family_id = id WHERE family_id IS NULL;
ALTER TABLE refresh_tokens ALTER COLUMN family_id SET NOT NULL;
CREATE INDEX ix_refresh_tokens_family ON refresh_tokens(family_id);

-- Password reset tokens.
CREATE TABLE password_reset_tokens (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id    UUID NOT NULL REFERENCES app_users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX ix_password_reset_tokens_user ON password_reset_tokens(user_id);

-- Confirmed receipt is linked to exactly one expense.
ALTER TABLE expenses ADD COLUMN receipt_id UUID REFERENCES receipts(id) ON DELETE SET NULL;
CREATE UNIQUE INDEX ux_expenses_receipt ON expenses(receipt_id) WHERE receipt_id IS NOT NULL;

-- Business invariants that are now enforced by API services as well.
CREATE UNIQUE INDEX ux_expense_allocations_expense_work ON expense_allocations(expense_id, work_id);
CREATE INDEX ix_expense_allocations_work ON expense_allocations(work_id);
CREATE UNIQUE INDEX ux_legal_documents_active_type ON legal_documents(document_type) WHERE active;
CREATE INDEX ix_app_users_lower_email ON app_users (lower(email));

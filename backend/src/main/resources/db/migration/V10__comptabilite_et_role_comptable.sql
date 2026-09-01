-- Module comptabilité et rôle dédié au siège administratif.

INSERT INTO roles (id, name) VALUES ('COMPTABLE', 'Comptable')
ON CONFLICT (id) DO NOTHING;

ALTER TABLE app_users DROP CONSTRAINT IF EXISTS chk_user_role;
ALTER TABLE app_users ADD CONSTRAINT chk_user_role
    CHECK (role_id IN ('ADMINISTRATEUR', 'RESPONSABLE_PRODUCTION', 'COMPTABLE'));

-- Charges d'exploitation. Les produits et les achats matières restent portés
-- respectivement par sales.total_amount et lots.purchase_amount.
CREATE TABLE IF NOT EXISTS expenses (
    id UUID PRIMARY KEY,
    label VARCHAR(255) NOT NULL,
    category VARCHAR(40) NOT NULL,
    amount NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    expense_date DATE NOT NULL,
    notes VARCHAR(1000) NOT NULL DEFAULT '',
    created_by VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

ALTER TABLE expenses DROP CONSTRAINT IF EXISTS chk_expense_category;
ALTER TABLE expenses ADD CONSTRAINT chk_expense_category CHECK (
    category IN ('SALAIRES', 'ENERGIE', 'PRODUITS_CHIMIQUES', 'MAINTENANCE', 'TRANSPORT', 'LOYER', 'TAXES', 'AUTRE'));

CREATE INDEX IF NOT EXISTS idx_expenses_date ON expenses (expense_date DESC);

COMMENT ON TABLE expenses IS 'Charges d''exploitation saisies par le département comptabilité.';
COMMENT ON COLUMN expenses.created_by IS 'Nom utilisateur ayant enregistré la charge.';

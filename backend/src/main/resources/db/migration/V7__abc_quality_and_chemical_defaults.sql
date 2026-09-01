-- Domain alignment for newly initialized databases.
-- Existing development databases are deliberately not auto-migrated by the startup script.
-- ABC is one business quality. Legacy A/B/C rows are normalized by V9.
UPDATE chemical_products SET min_stock = 20 WHERE min_stock IS NULL OR min_stock < 20;
UPDATE chemical_products SET stock = 150 WHERE stock = 0 AND NOT EXISTS (
    SELECT 1 FROM chemical_stock_movements m WHERE m.chemical_id = chemical_products.id
);

ALTER TABLE treatment_records DROP COLUMN IF EXISTS chemical_formula;

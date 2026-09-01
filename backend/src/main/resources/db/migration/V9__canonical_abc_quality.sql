-- Canonical quality model: ABC is one quality, alongside D and E.
-- Migrate legacy A/B/C data to the single canonical ABC value.

UPDATE lot_quality_balances
SET quality = 'ABC'
WHERE UPPER(TRIM(quality)) IN ('A', 'B', 'C');

UPDATE sales
SET quality = 'ABC'
WHERE UPPER(TRIM(quality)) IN ('A', 'B', 'C');

ALTER TABLE lot_quality_balances
    DROP CONSTRAINT IF EXISTS chk_lqb_quality;
ALTER TABLE lot_quality_balances
    ADD CONSTRAINT chk_lqb_quality CHECK (quality IN ('ABC','D','E'));

ALTER TABLE sales
    DROP CONSTRAINT IF EXISTS sales_quality_check;
ALTER TABLE sales
    ADD CONSTRAINT sales_quality_check CHECK (quality IN ('ABC','D','E'));

COMMENT ON COLUMN lot_quality_balances.quality IS
    'Qualité métier canonique : ABC, D ou E. Les anciennes classes A/B/C sont regroupées dans ABC.';
COMMENT ON COLUMN sales.quality IS
    'Qualité métier canonique : ABC, D ou E.';

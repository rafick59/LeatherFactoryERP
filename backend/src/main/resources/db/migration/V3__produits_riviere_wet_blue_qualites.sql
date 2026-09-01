-- Gestion du produit intermédiaire issu de Rivière : Wet Blue classé A/B/C/D/E.
ALTER TABLE lot_quality_balances
    ADD COLUMN IF NOT EXISTS stage VARCHAR(30),
    ADD COLUMN IF NOT EXISTS product_type VARCHAR(40);

-- Conversion des anciennes qualités de l'ancienne nomenclature vers A/B/C.
UPDATE lot_quality_balances SET quality = 'A' WHERE LOWER(quality) IN ('premier', '1er choix');
UPDATE lot_quality_balances SET quality = 'B' WHERE LOWER(quality) IN ('deuxieme', '2ème choix', '2eme choix');
UPDATE lot_quality_balances SET quality = 'C' WHERE LOWER(quality) IN ('troisieme', '3ème choix', '3eme choix');

UPDATE lot_quality_balances SET stage = 'FINITION' WHERE stage IS NULL;
UPDATE lot_quality_balances SET product_type = 'CUIR_FINI' WHERE product_type IS NULL;

ALTER TABLE lot_quality_balances
    ALTER COLUMN stage SET NOT NULL,
    ALTER COLUMN product_type SET NOT NULL;

ALTER TABLE lot_quality_balances
    DROP CONSTRAINT IF EXISTS lot_quality_balances_lot_id_quality_key;

ALTER TABLE lot_quality_balances
    ADD CONSTRAINT uq_lot_balance_stage_quality UNIQUE (lot_id, stage, quality);

CREATE INDEX IF NOT EXISTS idx_lqb_lot_stage ON lot_quality_balances (lot_id, stage);

-- Une vente conserve l'étape à laquelle le produit a été vendu.
ALTER TABLE sales ADD COLUMN IF NOT EXISTS stage VARCHAR(30);
UPDATE sales SET stage = CASE
    WHEN quality IN ('A','B','C','D','E') AND unit IN ('kg','douzaine','piece') THEN 'RIVIERE'
    ELSE 'FINITION'
END WHERE stage IS NULL;
ALTER TABLE sales ALTER COLUMN stage SET NOT NULL;

ALTER TABLE sales DROP CONSTRAINT IF EXISTS sales_quality_check;
ALTER TABLE sales ADD CONSTRAINT sales_quality_check CHECK (quality IN ('A','B','C','D','E'));

COMMENT ON COLUMN lot_quality_balances.stage IS 'Étape de production actuelle du stock : RIVIERE, ROUTANAGE ou FINITION.';
COMMENT ON COLUMN lot_quality_balances.product_type IS 'Produit correspondant à l''étape : WET_BLUE, CUIR_ROUTANE ou CUIR_FINI.';
COMMENT ON COLUMN lot_quality_balances.quality IS 'Classe qualité du produit : A, B, C, D ou E.';

ALTER TABLE lot_quality_balances DROP CONSTRAINT IF EXISTS chk_lqb_stage_type;
ALTER TABLE lot_quality_balances ADD CONSTRAINT chk_lqb_stage_type CHECK (
    (stage = 'RIVIERE' AND product_type = 'WET_BLUE') OR
    (stage = 'ROUTANAGE' AND product_type = 'CUIR_ROUTANE') OR
    (stage = 'FINITION' AND product_type = 'CUIR_FINI')
);
ALTER TABLE lot_quality_balances DROP CONSTRAINT IF EXISTS chk_lqb_quality;
ALTER TABLE lot_quality_balances ADD CONSTRAINT chk_lqb_quality CHECK (quality IN ('A','B','C','D','E'));
ALTER TABLE sales DROP CONSTRAINT IF EXISTS chk_sales_stage;
ALTER TABLE sales ADD CONSTRAINT chk_sales_stage CHECK (stage IN ('RIVIERE','ROUTANAGE','FINITION'));

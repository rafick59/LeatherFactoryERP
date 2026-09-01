-- Qualité d'achat (1ère, 2ème, écart) sur les lots + formule chimique et poids d'entrée des traitements.
ALTER TABLE lots ADD COLUMN IF NOT EXISTS purchase_quality VARCHAR(20);
ALTER TABLE treatment_records ADD COLUMN IF NOT EXISTS chemical_formula VARCHAR(500);
ALTER TABLE treatment_records ADD COLUMN IF NOT EXISTS input_kilograms NUMERIC(14, 3);

COMMENT ON COLUMN lots.purchase_quality IS 'Qualité d''achat de la peau : PREMIER (1ère), DEUXIEME (2ème) ou ECART.';
COMMENT ON COLUMN treatment_records.chemical_formula IS 'Formule chimique utilisée pendant le traitement.';
COMMENT ON COLUMN treatment_records.input_kilograms IS 'Poids du lot concerné en kg au moment du traitement.';

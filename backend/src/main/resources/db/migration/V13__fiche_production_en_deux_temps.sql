-- La fiche de production se remplit en deux temps : les paramètres d'entrée sont enregistrés
-- au lancement du traitement, les résultats sont saisis à la fin, éventuellement bien plus tard.

ALTER TABLE treatment_records ADD COLUMN IF NOT EXISTS status VARCHAR(20);
UPDATE treatment_records SET status = 'TERMINE' WHERE status IS NULL;
ALTER TABLE treatment_records ALTER COLUMN status SET NOT NULL;

ALTER TABLE treatment_records DROP CONSTRAINT IF EXISTS chk_treatment_status;
ALTER TABLE treatment_records ADD CONSTRAINT chk_treatment_status
    CHECK (status IN ('EN_COURS', 'TERMINE'));

-- Les résultats ne sont plus connus au moment de l'ouverture de la fiche.
ALTER TABLE treatment_records ALTER COLUMN output_pieces DROP NOT NULL;
ALTER TABLE treatment_records ALTER COLUMN waste_pieces DROP NOT NULL;

-- Fin prévue = début + durée ; la fin réelle est renseignée à la saisie des résultats.
ALTER TABLE treatment_records ADD COLUMN IF NOT EXISTS expected_end_at TIMESTAMP;
UPDATE treatment_records
SET expected_end_at = started_at + make_interval(mins => treatment_minutes)
WHERE expected_end_at IS NULL;
ALTER TABLE treatment_records ALTER COLUMN expected_end_at SET NOT NULL;

ALTER TABLE treatment_records ALTER COLUMN completed_at DROP NOT NULL;

ALTER TABLE treatment_records ADD COLUMN IF NOT EXISTS results_recorded_at TIMESTAMP WITH TIME ZONE;
UPDATE treatment_records SET results_recorded_at = now()
WHERE results_recorded_at IS NULL AND status = 'TERMINE';

CREATE INDEX IF NOT EXISTS idx_treatment_status ON treatment_records (status, expected_end_at);

COMMENT ON COLUMN treatment_records.status IS
    'EN_COURS tant que les résultats ne sont pas saisis, TERMINE ensuite.';
COMMENT ON COLUMN treatment_records.expected_end_at IS
    'Fin prévue, calculée au lancement à partir du début et de la durée. Sert aux notifications.';
COMMENT ON COLUMN treatment_records.completed_at IS
    'Fin réelle du traitement, renseignée lors de la saisie des résultats.';

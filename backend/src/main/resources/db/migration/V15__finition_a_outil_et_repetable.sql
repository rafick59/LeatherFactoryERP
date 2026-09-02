-- La Finition ne mobilise pas de foulon mais un outil, et se répète autant de fois
-- que le lot le demande : chaque passage a son opérateur et son outil.

ALTER TABLE treatment_records ADD COLUMN IF NOT EXISTS tool_name VARCHAR(120);

-- Le foulon devient facultatif : il ne concerne plus que la Rivière et le Routanage.
ALTER TABLE treatment_records ALTER COLUMN drum_number DROP NOT NULL;
UPDATE treatment_records SET drum_number = NULL WHERE stage = 'FINITION' AND drum_number = '';

COMMENT ON COLUMN treatment_records.tool_name IS
    'Outil de finition employé. Nul pour la Rivière et le Routanage, qui passent au foulon.';
COMMENT ON COLUMN treatment_records.drum_number IS
    'Foulon utilisé. Nul en Finition, qui travaille à l''outil.';

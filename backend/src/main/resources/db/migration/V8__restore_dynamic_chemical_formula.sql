-- Keep the generated treatment formula used for reusable/dynamic recipes.
ALTER TABLE treatment_records
    ADD COLUMN IF NOT EXISTS chemical_formula VARCHAR(4000);

COMMENT ON COLUMN treatment_records.chemical_formula IS
    'Formule dynamique : produits chimiques utilisés et quantités, ex. Borron SAF*2.5 kg + Chaux éteinte*4 kg.';

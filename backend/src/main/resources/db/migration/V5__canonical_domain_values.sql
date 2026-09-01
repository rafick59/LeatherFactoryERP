-- Canonical domain values: one vocabulary shared by PostgreSQL, JPA and React.

-- Pause the legacy FK while role identifiers are normalized.
ALTER TABLE app_users DROP CONSTRAINT IF EXISTS app_users_role_id_fkey;

UPDATE lots SET hide_kind = UPPER(hide_kind), status = UPPER(status);
UPDATE treatment_records SET stage = UPPER(stage);
UPDATE lot_events SET event_type = UPPER(event_type);
UPDATE lot_quality_balances SET stage = UPPER(stage), product_type = UPPER(product_type), quality = UPPER(quality);
UPDATE sales SET stage = UPPER(stage), quality = UPPER(quality), unit = UPPER(unit);

UPDATE roles SET id = 'ADMINISTRATEUR', name = 'Administrateur' WHERE LOWER(id) = 'administrateur';
UPDATE roles SET id = 'RESPONSABLE_PRODUCTION', name = 'Responsable production' WHERE LOWER(id) = 'responsable production';
UPDATE app_users SET role_id = 'ADMINISTRATEUR' WHERE LOWER(role_id) = 'administrateur';
UPDATE app_users SET role_id = 'RESPONSABLE_PRODUCTION' WHERE LOWER(role_id) = 'responsable production';

ALTER TABLE app_users ADD CONSTRAINT app_users_role_id_fkey FOREIGN KEY (role_id) REFERENCES roles(id);

ALTER TABLE lots DROP CONSTRAINT IF EXISTS chk_lot_hide_kind;
ALTER TABLE lots ADD CONSTRAINT chk_lot_hide_kind CHECK (hide_kind IN ('BOVIN','OVIN','CAPRIN'));
ALTER TABLE lots DROP CONSTRAINT IF EXISTS chk_lot_status;
ALTER TABLE lots ADD CONSTRAINT chk_lot_status CHECK (status IN ('RECU','RIVIERE','ROUTANAGE','FINI','VENDU'));
ALTER TABLE treatment_records DROP CONSTRAINT IF EXISTS chk_treatment_stage;
ALTER TABLE treatment_records ADD CONSTRAINT chk_treatment_stage CHECK (stage IN ('RIVIERE','ROUTANAGE','FINITION'));
ALTER TABLE lot_events DROP CONSTRAINT IF EXISTS chk_lot_event_type;
ALTER TABLE lot_events ADD CONSTRAINT chk_lot_event_type CHECK (event_type IN ('RECEPTION','TREATMENT_COMPLETED','QUALITY','SALE'));
ALTER TABLE sales DROP CONSTRAINT IF EXISTS chk_sales_unit;
ALTER TABLE sales ADD CONSTRAINT chk_sales_unit CHECK (unit IN ('KG','PIECE','DOUZAINE','PIED_CARRE'));
ALTER TABLE app_users DROP CONSTRAINT IF EXISTS chk_user_role;
ALTER TABLE app_users ADD CONSTRAINT chk_user_role CHECK (role_id IN ('ADMINISTRATEUR','RESPONSABLE_PRODUCTION'));

ALTER TABLE lot_quality_balances DROP CONSTRAINT IF EXISTS chk_lqb_stage_type;
ALTER TABLE lot_quality_balances ADD CONSTRAINT chk_lqb_stage_type CHECK (
    (stage = 'RIVIERE' AND product_type = 'WET_BLUE') OR
    (stage = 'ROUTANAGE' AND product_type = 'CUIR_ROUTANE') OR
    (stage = 'FINITION' AND product_type = 'CUIR_FINI')
);

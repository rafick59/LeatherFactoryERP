-- Données utilisateur : CIN et téléphone tunisiens au format strict.
-- Les colonnes restent VARCHAR pour préserver les zéros initiaux.

-- Corrige le téléphone de l'administrateur de démonstration créé par V2.
UPDATE app_users
SET telephone = '21234567'
WHERE username = 'admin' AND telephone = '212345678';

ALTER TABLE app_users DROP CONSTRAINT IF EXISTS chk_user_cin;
ALTER TABLE app_users ADD CONSTRAINT chk_user_cin
    CHECK (cin ~ '^[01][0-9]{7}$') NOT VALID;

ALTER TABLE app_users DROP CONSTRAINT IF EXISTS chk_user_phone;
ALTER TABLE app_users ADD CONSTRAINT chk_user_phone
    CHECK (telephone ~ '^[24579][0-9]{7}$') NOT VALID;

COMMENT ON COLUMN app_users.cin IS 'CIN tunisienne : exactement 8 chiffres, premier chiffre 0 ou 1.';
COMMENT ON COLUMN app_users.telephone IS 'Téléphone tunisien : exactement 8 chiffres, premier chiffre 2, 4, 5, 7 ou 9.';

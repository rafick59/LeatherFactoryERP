-- L'achat devient une entité autonome et le lot un regroupement d'achats.
-- Un lot rassemble un ou plusieurs achats de MEME espèce et de MEME qualité d'achat ;
-- la mise en lots est l'étape qui sépare la réception fournisseur de la production.

CREATE TABLE IF NOT EXISTS purchases (
    id VARCHAR(40) PRIMARY KEY,
    supplier_name VARCHAR(255) NOT NULL,
    hide_kind VARCHAR(30) NOT NULL,
    purchase_quality VARCHAR(20) NOT NULL,
    pieces INTEGER NOT NULL CHECK (pieces > 0),
    kilograms NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (kilograms >= 0),
    unit_price NUMERIC(14, 3) NOT NULL CHECK (unit_price >= 0),
    total_amount NUMERIC(14, 2) NOT NULL CHECK (total_amount >= 0),
    purchase_date DATE NOT NULL,
    lot_id VARCHAR(40) REFERENCES lots(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

ALTER TABLE purchases DROP CONSTRAINT IF EXISTS chk_purchase_hide_kind;
ALTER TABLE purchases ADD CONSTRAINT chk_purchase_hide_kind
    CHECK (hide_kind IN ('BOVIN', 'OVIN', 'CAPRIN'));

ALTER TABLE purchases DROP CONSTRAINT IF EXISTS chk_purchase_quality;
ALTER TABLE purchases ADD CONSTRAINT chk_purchase_quality
    CHECK (purchase_quality IN ('PREMIER', 'DEUXIEME', 'ECART'));

CREATE INDEX IF NOT EXISTS idx_purchases_lot ON purchases (lot_id);
CREATE INDEX IF NOT EXISTS idx_purchases_date ON purchases (purchase_date DESC);

-- Reprise de l'historique : chaque lot déjà payé devient un achat unique rattaché à ce lot.
-- Le contrôle "pieces > 0" ne s'applique qu'aux nouvelles saisies : les anciens lots bovins
-- ont été enregistrés au kilogramme seul, on leur attribue donc au moins une peau.
INSERT INTO purchases (
    id, supplier_name, hide_kind, purchase_quality, pieces, kilograms,
    unit_price, total_amount, purchase_date, lot_id, created_at
)
SELECT
    'ACH-' || EXTRACT(YEAR FROM lot.reception_date)::int || '-' || LPAD((ROW_NUMBER() OVER (ORDER BY lot.created_at))::text, 3, '0'),
    lot.supplier_name,
    lot.hide_kind,
    COALESCE(lot.purchase_quality, 'PREMIER'),
    GREATEST(lot.received_pieces, 1),
    lot.received_weight_kg,
    CASE
        WHEN lot.hide_kind = 'BOVIN' AND lot.received_weight_kg > 0
            THEN ROUND(lot.purchase_amount / lot.received_weight_kg, 3)
        WHEN lot.hide_kind <> 'BOVIN' AND lot.received_pieces > 0
            THEN ROUND(lot.purchase_amount / lot.received_pieces, 3)
        ELSE 0
    END,
    lot.purchase_amount,
    lot.reception_date,
    lot.id,
    lot.created_at
FROM lots lot
WHERE lot.purchase_amount > 0
  AND NOT EXISTS (SELECT 1 FROM purchases existing WHERE existing.lot_id = lot.id);

COMMENT ON TABLE purchases IS
    'Réceptions fournisseurs. lot_id est nul tant que l''achat n''a pas été affecté à un lot de production.';
COMMENT ON COLUMN purchases.pieces IS
    'Nombre de peaux reçues, renseigné pour toutes les espèces y compris le bovin.';
COMMENT ON COLUMN purchases.kilograms IS
    'Poids reçu ; nul pour les espèces achetées à la pièce.';

-- Le lot porte désormais la somme de ses achats.
COMMENT ON COLUMN lots.purchase_amount IS
    'Somme des montants des achats rattachés au lot. La comptabilité lit purchases, pas cette colonne.';

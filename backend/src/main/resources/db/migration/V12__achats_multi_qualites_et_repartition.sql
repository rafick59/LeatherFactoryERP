-- Un achat porte plusieurs qualités, chacune avec sa quantité et son prix.
-- Une ligne d'achat peut alimenter plusieurs lots : la répartition est tracée par lot_allocations.

CREATE TABLE IF NOT EXISTS purchase_lines (
    id UUID PRIMARY KEY,
    purchase_id VARCHAR(40) NOT NULL REFERENCES purchases(id) ON DELETE CASCADE,
    purchase_quality VARCHAR(20) NOT NULL,
    pieces INTEGER NOT NULL CHECK (pieces > 0),
    kilograms NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (kilograms >= 0),
    unit_price NUMERIC(14, 3) NOT NULL CHECK (unit_price >= 0),
    total_amount NUMERIC(14, 2) NOT NULL CHECK (total_amount >= 0),
    UNIQUE (purchase_id, purchase_quality)
);

ALTER TABLE purchase_lines DROP CONSTRAINT IF EXISTS chk_purchase_line_quality;
ALTER TABLE purchase_lines ADD CONSTRAINT chk_purchase_line_quality
    CHECK (purchase_quality IN ('PREMIER', 'DEUXIEME', 'ECART'));

CREATE INDEX IF NOT EXISTS idx_purchase_lines_purchase ON purchase_lines (purchase_id);

-- Reprise : chaque achat existant devient une ligne unique portant sa qualité d'origine.
INSERT INTO purchase_lines (id, purchase_id, purchase_quality, pieces, kilograms, unit_price, total_amount)
SELECT gen_random_uuid(), p.id, p.purchase_quality, p.pieces, p.kilograms, p.unit_price, p.total_amount
FROM purchases p
WHERE NOT EXISTS (SELECT 1 FROM purchase_lines l WHERE l.purchase_id = p.id);

-- Répartition d'une ligne d'achat vers un lot. Une ligne peut être servie à plusieurs lots,
-- un lot ne reçoit que des lignes de même espèce et de même qualité.
CREATE TABLE IF NOT EXISTS lot_allocations (
    id UUID PRIMARY KEY,
    lot_id VARCHAR(40) NOT NULL REFERENCES lots(id) ON DELETE CASCADE,
    purchase_line_id UUID NOT NULL REFERENCES purchase_lines(id),
    pieces INTEGER NOT NULL CHECK (pieces > 0),
    kilograms NUMERIC(14, 3) NOT NULL DEFAULT 0 CHECK (kilograms >= 0),
    amount NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (amount >= 0),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_lot_allocations_lot ON lot_allocations (lot_id);
CREATE INDEX IF NOT EXISTS idx_lot_allocations_line ON lot_allocations (purchase_line_id);

-- Reprise : les achats déjà rattachés à un lot deviennent des répartitions totales.
INSERT INTO lot_allocations (id, lot_id, purchase_line_id, pieces, kilograms, amount, created_at)
SELECT gen_random_uuid(), p.lot_id, l.id, l.pieces, l.kilograms, l.total_amount, p.created_at
FROM purchases p
JOIN purchase_lines l ON l.purchase_id = p.id
WHERE p.lot_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM lot_allocations a WHERE a.purchase_line_id = l.id);

-- Les colonnes déplacées vers purchase_lines quittent l'en-tête d'achat.
-- lot_id disparaît également : le rattachement passe désormais par lot_allocations.
ALTER TABLE purchases DROP COLUMN IF EXISTS purchase_quality;
ALTER TABLE purchases DROP COLUMN IF EXISTS pieces;
ALTER TABLE purchases DROP COLUMN IF EXISTS kilograms;
ALTER TABLE purchases DROP COLUMN IF EXISTS unit_price;
ALTER TABLE purchases DROP COLUMN IF EXISTS lot_id;

COMMENT ON TABLE purchase_lines IS
    'Répartition d''un achat par qualité : quantité et prix propres à chaque grade.';
COMMENT ON TABLE lot_allocations IS
    'Quantités d''une ligne d''achat affectées à un lot. Une ligne peut alimenter plusieurs lots.';
COMMENT ON COLUMN purchases.total_amount IS
    'Somme des montants des lignes de qualité de l''achat.';

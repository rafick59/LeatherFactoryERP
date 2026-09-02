-- Le lancement d'un traitement est désormais un événement de lot à part entière,
-- distinct de sa clôture : la fiche de production s'ouvre puis se referme.

ALTER TABLE lot_events DROP CONSTRAINT IF EXISTS chk_lot_event_type;
ALTER TABLE lot_events ADD CONSTRAINT chk_lot_event_type
    CHECK (event_type IN ('RECEPTION', 'TREATMENT_STARTED', 'TREATMENT_COMPLETED', 'QUALITY', 'SALE'));

-- Les notifications sont déduites de l'état courant (traitements en cours, stocks bas) et
-- n'existent pas en base. Seule leur lecture se stocke, et par utilisateur : ce que le
-- responsable production a ouvert ne concerne pas le comptable.
--
-- La clé est celle que le serveur calcule pour la notification. Elle disparaît avec la
-- situation qui l'a produite ; les lignes devenues orphelines sont purgées à la lecture.

CREATE TABLE IF NOT EXISTS notification_reads (
    id               UUID         PRIMARY KEY,
    user_id          UUID         NOT NULL REFERENCES app_users (id) ON DELETE CASCADE,
    notification_key VARCHAR(120) NOT NULL,
    read_at          TIMESTAMP    NOT NULL,
    CONSTRAINT uq_notification_read UNIQUE (user_id, notification_key)
);

CREATE INDEX IF NOT EXISTS idx_notification_reads_user ON notification_reads (user_id);

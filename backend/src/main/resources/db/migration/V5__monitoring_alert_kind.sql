-- une alerte a maintenant un type pour distinguer un seuil dépassé d'une vérification sur place
ALTER TABLE monitoring.alert ADD COLUMN kind TEXT NOT NULL DEFAULT 'OUT_OF_NORMAL_RANGE'
    CHECK (kind IN ('OUT_OF_NORMAL_RANGE', 'ON_SITE_CHECK'));
ALTER TABLE monitoring.alert ALTER COLUMN kind DROP DEFAULT;

-- toujours une seule alerte active par sujet et par grandeur mais maintenant pour chaque type
DROP INDEX monitoring.alert_one_active_per_subject;
CREATE UNIQUE INDEX alert_one_active_per_subject
    ON monitoring.alert (subject_type, subject_id, quantity, kind)
    WHERE status <> 'RESOLVED';

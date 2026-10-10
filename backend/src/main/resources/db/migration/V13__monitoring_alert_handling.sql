-- qui a pris en charge une alerte et quand et qui l'a fermée à la main
ALTER TABLE monitoring.alert
    ADD COLUMN acknowledged_by TEXT,
    ADD COLUMN acknowledged_at TIMESTAMPTZ,
    ADD COLUMN resolved_by     TEXT;

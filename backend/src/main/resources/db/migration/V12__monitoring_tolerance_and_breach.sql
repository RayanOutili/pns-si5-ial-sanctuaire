-- une tolérance autour des seuils et une durée minimale hors plage avant d'ouvrir une alerte
ALTER TABLE monitoring.normal_range
    ADD COLUMN tolerance DOUBLE PRECISION NOT NULL DEFAULT 0 CHECK (tolerance >= 0),
    ADD COLUMN min_duration_seconds INTEGER NOT NULL DEFAULT 0 CHECK (min_duration_seconds >= 0);

-- les dépassements en cours qui n'ont pas encore duré assez longtemps
CREATE TABLE monitoring.breach (
    subject_type TEXT        NOT NULL,
    subject_id   TEXT        NOT NULL,
    quantity     TEXT        NOT NULL,
    since        TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (subject_type, subject_id, quantity)
);

-- le bassin de démo ferme ses alertes un demi-degré en dessous du seuil
UPDATE monitoring.normal_range SET tolerance = 0.5
WHERE subject_type = 'enclosure' AND subject_id = 'bassin-loutres' AND quantity = 'water_temperature';

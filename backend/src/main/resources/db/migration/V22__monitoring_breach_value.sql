-- un dépassement garde sa valeur pour ouvrir l'alerte même si le capteur ne renvoie plus rien
ALTER TABLE monitoring.breach
    ADD COLUMN last_value DOUBLE PRECISION NOT NULL DEFAULT 0,
    ADD COLUMN unit       TEXT             NOT NULL DEFAULT '';

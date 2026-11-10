-- chaque capteur a une fréquence attendue et une date d'installation pour repérer ceux qui se taisent
ALTER TABLE registry.sensor
    ADD COLUMN expected_interval_seconds INTEGER     NOT NULL DEFAULT 300 CHECK (expected_interval_seconds > 0),
    ADD COLUMN installed_at              TIMESTAMPTZ NOT NULL DEFAULT now();

-- la sonde envoie souvent et la balance un peu moins
UPDATE registry.sensor SET expected_interval_seconds = 30 WHERE device_id = 't7';
UPDATE registry.sensor SET expected_interval_seconds = 60 WHERE device_id = 'b12';
-- le capteur de porte n'envoie que ses changements d'état donc on lui laisse une journée
UPDATE registry.sensor SET expected_interval_seconds = 86400 WHERE device_id = 'p3';

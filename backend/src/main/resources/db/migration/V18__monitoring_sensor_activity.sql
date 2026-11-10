-- la date de la dernière mesure reçue de chaque capteur pour repérer ceux qui se taisent
CREATE TABLE monitoring.sensor_activity (
    device_id    TEXT        PRIMARY KEY,
    last_seen_at TIMESTAMPTZ NOT NULL
);

-- Bounded context Registre : les enclos et les capteurs installés
CREATE SCHEMA IF NOT EXISTS registry;

CREATE TABLE registry.enclosure (
    id       TEXT PRIMARY KEY,
    name     TEXT    NOT NULL,
    type     TEXT    NOT NULL CHECK (type IN ('terrestrial', 'aquatic', 'aviary')),
    capacity INTEGER NOT NULL CHECK (capacity > 0)
);

-- Un capteur mesure une grandeur pour un sujet : un animal ou un enclos
CREATE TABLE registry.sensor (
    device_id    TEXT PRIMARY KEY,
    quantity     TEXT NOT NULL,
    subject_type TEXT NOT NULL CHECK (subject_type IN ('enclosure', 'animal')),
    subject_id   TEXT NOT NULL
);

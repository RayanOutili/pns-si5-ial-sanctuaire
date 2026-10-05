-- Base des mesures du ms télémétrie, créée au premier démarrage du conteneur
CREATE EXTENSION IF NOT EXISTS timescaledb;

CREATE TABLE IF NOT EXISTS measurements (
    recorded_at  TIMESTAMPTZ      NOT NULL,
    device_id    TEXT             NOT NULL,
    quantity     TEXT             NOT NULL,
    value        DOUBLE PRECISION NOT NULL,
    unit         TEXT             NOT NULL,
    subject_type TEXT,
    subject_id   TEXT,
    -- Un capteur n'envoie qu'une valeur par grandeur et par instant. Ça évite les
    -- doublons quand le broker renvoie un message déjà reçu (QoS 1).
    PRIMARY KEY (recorded_at, device_id, quantity)
);

-- Découpage automatique de la table par tranches de temps
SELECT create_hypertable('measurements', by_range('recorded_at'), if_not_exists => TRUE);

-- Pour retrouver vite les dernières mesures d'un animal ou d'un enclos
CREATE INDEX IF NOT EXISTS measurements_subject_idx
    ON measurements (subject_id, quantity, recorded_at DESC);

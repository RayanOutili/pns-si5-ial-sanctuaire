-- Bounded context Soins quotidiens : observations et repas notés par les soigneurs
CREATE SCHEMA IF NOT EXISTS care;

CREATE TABLE care.observation (
    id          UUID PRIMARY KEY,
    animal_id   TEXT        NOT NULL,
    keeper_id   TEXT        NOT NULL,
    type        TEXT        NOT NULL CHECK (type IN ('OBSERVATION', 'MEAL')),
    content     TEXT        NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL,
    flagged     BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE INDEX observation_animal_idx ON care.observation (animal_id, recorded_at DESC);

-- le contexte dossier médical avec un dossier par animal qui regroupe tout le reste
-- pas de clé étrangère vers le registre ni vers les soins car un module ne dépend pas des tables d'un autre
CREATE SCHEMA IF NOT EXISTS medical;

-- la racine de l'agrégat et sa version protège contre deux écritures en même temps sur le même dossier
CREATE TABLE medical.medical_record (
    animal_id  TEXT PRIMARY KEY,
    version    BIGINT      NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE medical.consultation (
    id           UUID PRIMARY KEY,
    animal_id    TEXT        NOT NULL REFERENCES medical.medical_record (animal_id),
    veterinarian TEXT        NOT NULL,
    diagnosis    TEXT        NOT NULL CHECK (btrim(diagnosis) <> ''),
    notes        TEXT,
    consulted_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX consultation_animal ON medical.consultation (animal_id, consulted_at DESC);

-- end_date reste vide tant que le traitement n'est pas clôturé
CREATE TABLE medical.treatment (
    id               UUID PRIMARY KEY,
    animal_id        TEXT NOT NULL REFERENCES medical.medical_record (animal_id),
    consultation_id  UUID REFERENCES medical.consultation (id),
    prescribed_by    TEXT NOT NULL,
    name             TEXT NOT NULL CHECK (btrim(name) <> ''),
    dosage           TEXT,
    start_date       DATE NOT NULL,
    planned_end_date DATE,
    end_date         DATE,
    closed_by        TEXT,
    closed_at        TIMESTAMPTZ,
    CHECK (planned_end_date IS NULL OR planned_end_date >= start_date),
    CHECK (end_date IS NULL OR end_date >= start_date),
    CHECK ((end_date IS NULL) = (closed_by IS NULL) AND (end_date IS NULL) = (closed_at IS NULL))
);

CREATE INDEX treatment_animal ON medical.treatment (animal_id, start_date DESC);

-- les observations signalées par les soigneurs gardées telles qu'elles ont été écrites
CREATE TABLE medical.flagged_observation (
    observation_id UUID PRIMARY KEY,
    animal_id      TEXT        NOT NULL REFERENCES medical.medical_record (animal_id),
    author         TEXT        NOT NULL,
    content        TEXT        NOT NULL,
    observed_at    TIMESTAMPTZ NOT NULL,
    flagged_by     TEXT        NOT NULL,
    flagged_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX flagged_observation_animal ON medical.flagged_observation (animal_id, observed_at DESC);

-- le journal des modifications écrit en même temps que chaque écriture dans le dossier
CREATE TABLE medical.journal_entry (
    id        UUID PRIMARY KEY,
    animal_id TEXT        NOT NULL REFERENCES medical.medical_record (animal_id),
    done_by   TEXT        NOT NULL,
    action    TEXT        NOT NULL CHECK (action IN ('CONSULTATION_ADDED', 'TREATMENT_STARTED',
                                                     'TREATMENT_CLOSED', 'OBSERVATION_ATTACHED')),
    target_id UUID        NOT NULL,
    summary   TEXT        NOT NULL,
    done_at   TIMESTAMPTZ NOT NULL
);

CREATE INDEX journal_entry_animal ON medical.journal_entry (animal_id, done_at DESC);

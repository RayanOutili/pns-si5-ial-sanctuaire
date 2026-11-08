-- Bounded context Dossier Médical : dossiers, consultations, traitements, observations signalées et journal
CREATE SCHEMA IF NOT EXISTS medical;

CREATE TABLE medical.medical_record (
    id        UUID PRIMARY KEY,
    animal_id TEXT UNIQUE NOT NULL
);

CREATE TABLE medical.consultation (
    id                UUID PRIMARY KEY,
    medical_record_id UUID REFERENCES medical.medical_record(id) ON DELETE CASCADE,
    animal_id         TEXT NOT NULL,
    veterinarian      TEXT,
    diagnosis         TEXT NOT NULL,
    notes             TEXT,
    consulted_at      TIMESTAMPTZ NOT NULL
);

CREATE TABLE medical.treatment (
    id                UUID PRIMARY KEY,
    medical_record_id UUID REFERENCES medical.medical_record(id) ON DELETE CASCADE,
    animal_id         TEXT NOT NULL,
    prescribed_by     TEXT,
    name              TEXT NOT NULL,
    dosage            TEXT,
    description       TEXT,
    consultation_id   UUID,
    start_date        DATE NOT NULL,
    planned_end_date  DATE,
    end_date          DATE,
    is_ongoing        BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE medical.flagged_observation (
    id                UUID PRIMARY KEY,
    medical_record_id UUID REFERENCES medical.medical_record(id) ON DELETE CASCADE,
    observation_id    UUID NOT NULL,
    author            TEXT NOT NULL,
    text              TEXT NOT NULL,
    observed_at       TIMESTAMPTZ NOT NULL
);

CREATE TABLE medical.journal_entry (
    id                UUID PRIMARY KEY,
    medical_record_id UUID REFERENCES medical.medical_record(id) ON DELETE CASCADE,
    performed_by      TEXT NOT NULL,
    action            TEXT NOT NULL,
    target_id         TEXT NOT NULL,
    summary           TEXT NOT NULL,
    at                TIMESTAMPTZ NOT NULL
);

CREATE INDEX medical_consultation_animal_idx ON medical.consultation (animal_id);
CREATE INDEX medical_treatment_animal_idx ON medical.treatment (animal_id);
CREATE INDEX medical_flagged_obs_record_idx ON medical.flagged_observation (medical_record_id);
CREATE INDEX medical_journal_entry_record_idx ON medical.journal_entry (medical_record_id, at DESC);

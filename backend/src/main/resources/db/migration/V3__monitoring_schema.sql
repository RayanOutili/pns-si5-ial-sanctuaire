-- le contexte surveillance avec ses profils et ses alertes
CREATE SCHEMA IF NOT EXISTS monitoring;

-- une plage normale par sujet et par grandeur et l'ensemble forme le profil du sujet
CREATE TABLE monitoring.normal_range (
    subject_type TEXT             NOT NULL,
    subject_id   TEXT             NOT NULL,
    quantity     TEXT             NOT NULL,
    min_value    DOUBLE PRECISION NOT NULL,
    max_value    DOUBLE PRECISION NOT NULL,
    PRIMARY KEY (subject_type, subject_id, quantity),
    CHECK (min_value <= max_value)
);

CREATE TABLE monitoring.alert (
    id           UUID PRIMARY KEY,
    subject_type TEXT             NOT NULL,
    subject_id   TEXT             NOT NULL,
    quantity     TEXT             NOT NULL,
    value        DOUBLE PRECISION NOT NULL,
    unit         TEXT             NOT NULL,
    reason       TEXT             NOT NULL,
    status       TEXT             NOT NULL CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'RESOLVED')),
    raised_at    TIMESTAMPTZ      NOT NULL,
    resolved_at  TIMESTAMPTZ
);

-- la base garantit elle aussi une seule alerte active par sujet et par grandeur
CREATE UNIQUE INDEX alert_one_active_per_subject
    ON monitoring.alert (subject_type, subject_id, quantity)
    WHERE status <> 'RESOLVED';

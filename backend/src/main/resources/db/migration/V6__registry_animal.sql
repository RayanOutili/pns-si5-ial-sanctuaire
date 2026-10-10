-- les animaux du refuge avec leur fiche
CREATE TABLE registry.animal (
    id           TEXT PRIMARY KEY,
    name         TEXT NOT NULL,
    species      TEXT NOT NULL,
    sex          TEXT NOT NULL CHECK (sex IN ('FEMALE', 'MALE', 'UNKNOWN')),
    birth_date   DATE,
    arrival_date DATE NOT NULL,
    CHECK (birth_date IS NULL OR birth_date <= arrival_date)
);

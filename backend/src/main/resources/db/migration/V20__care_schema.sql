-- le contexte soins quotidiens avec les observations et les repas des soigneurs
-- pas de clé étrangère vers le registre car un module ne dépend pas des tables d'un autre
CREATE SCHEMA IF NOT EXISTS care;

CREATE TABLE care.observation (
    id          UUID PRIMARY KEY,
    animal_id   TEXT        NOT NULL,
    author      TEXT        NOT NULL,
    content     TEXT        NOT NULL CHECK (btrim(content) <> ''),
    observed_at TIMESTAMPTZ NOT NULL,
    -- remplis ensemble quand le soigneur signale l'observation au vétérinaire
    flagged_by  TEXT,
    flagged_at  TIMESTAMPTZ,
    CHECK ((flagged_by IS NULL) = (flagged_at IS NULL))
);

CREATE INDEX observation_animal ON care.observation (animal_id, observed_at DESC);

CREATE TABLE care.meal (
    id             UUID PRIMARY KEY,
    animal_id      TEXT             NOT NULL,
    author         TEXT             NOT NULL,
    meal_at        TIMESTAMPTZ      NOT NULL,
    food           TEXT             NOT NULL CHECK (btrim(food) <> ''),
    -- quantité servie en grammes
    quantity_grams DOUBLE PRECISION NOT NULL CHECK (quantity_grams > 0),
    eaten          TEXT             NOT NULL CHECK (eaten IN ('ALL', 'PARTLY', 'NOTHING'))
);

CREATE INDEX meal_animal ON care.meal (animal_id, meal_at DESC);

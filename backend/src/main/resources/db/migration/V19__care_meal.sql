-- Bounded context Soins quotidiens : repas notés par les soigneurs
CREATE TABLE care.meal (
    id             UUID PRIMARY KEY,
    animal_id      TEXT        NOT NULL,
    keeper_id      TEXT        NOT NULL,
    food           TEXT        NOT NULL,
    quantity_grams INTEGER     NOT NULL CHECK (quantity_grams > 0),
    eaten          TEXT        NOT NULL CHECK (eaten IN ('ALL', 'PARTLY', 'NOTHING')),
    meal_at        TIMESTAMPTZ NOT NULL
);

CREATE INDEX meal_animal_idx ON care.meal (animal_id, meal_at DESC);

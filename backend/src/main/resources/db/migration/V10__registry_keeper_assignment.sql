-- quels soigneurs s'occupent de quel enclos et depuis quand
-- keeper_id est l'identifiant du compte du soigneur que gère l'authentification
CREATE TABLE registry.keeper_assignment (
    id           BIGSERIAL PRIMARY KEY,
    keeper_id    TEXT NOT NULL,
    enclosure_id TEXT NOT NULL REFERENCES registry.enclosure (id),
    start_date   DATE NOT NULL,
    end_date     DATE,
    CHECK (end_date IS NULL OR end_date >= start_date)
);

-- un soigneur n'est affecté qu'une fois à la fois au même enclos
CREATE UNIQUE INDEX keeper_assignment_current
    ON registry.keeper_assignment (keeper_id, enclosure_id)
    WHERE end_date IS NULL;

-- où vit chaque animal et depuis quand
-- une affectation fermée reste en base pour l'historique et l'occupation sur 12 mois
CREATE TABLE registry.animal_assignment (
    id           BIGSERIAL PRIMARY KEY,
    animal_id    TEXT NOT NULL REFERENCES registry.animal (id),
    enclosure_id TEXT NOT NULL REFERENCES registry.enclosure (id),
    start_date   DATE NOT NULL,
    end_date     DATE,
    CHECK (end_date IS NULL OR end_date >= start_date)
);

-- un animal n'est que dans un seul enclos à la fois
CREATE UNIQUE INDEX animal_assignment_current
    ON registry.animal_assignment (animal_id)
    WHERE end_date IS NULL;

CREATE INDEX animal_assignment_enclosure
    ON registry.animal_assignment (enclosure_id, start_date);

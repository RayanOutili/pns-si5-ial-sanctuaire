-- observations et repas de démo pour Nayla
INSERT INTO care.observation (id, animal_id, keeper_id, type, content, recorded_at, flagged)
VALUES
    ('c0000000-0000-0000-0000-000000000001', 'nayla', 'camille', 'OBSERVATION',
     'Nayla est vive ce matin et s''amuse dans le bassin.', '2026-10-14 08:30:00+00', false),
    ('c0000000-0000-0000-0000-000000000002', 'nayla', 'camille', 'MEAL',
     'Ration consommée à 70 %. Léger manque d''appétit.', '2026-10-14 12:00:00+00', true);

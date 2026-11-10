-- la porte du bassin doit être fermée et une porte ouverte plus de 15 minutes ouvre une alerte
INSERT INTO monitoring.normal_range (subject_type, subject_id, quantity, min_value, max_value, tolerance,
                                     min_duration_seconds)
VALUES ('enclosure', 'bassin-loutres', 'door_state', 0, 0, 0, 900)
ON CONFLICT DO NOTHING;

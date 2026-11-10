-- Nayla porte une puce thermique lue par le lecteur à l'entrée de l'abri
INSERT INTO registry.sensor (device_id, quantity, subject_type, subject_id, expected_interval_seconds)
VALUES ('c21', 'body_temperature', 'animal', 'nayla', 600);

-- une loutre est entre 37,5 et 39,5 °C et une fièvre doit tenir 5 minutes pour ouvrir une alerte
INSERT INTO monitoring.normal_range (subject_type, subject_id, quantity, min_value, max_value, tolerance,
                                     min_duration_seconds)
VALUES ('animal', 'nayla', 'body_temperature', 37.5, 39.5, 0.2, 300);

-- le poids normal de Nayla est entre 8 et 12 kg avec une tolérance de 200 g pour fermer une alerte
INSERT INTO monitoring.normal_range (subject_type, subject_id, quantity, min_value, max_value, tolerance,
                                     min_duration_seconds)
VALUES ('animal', 'nayla', 'weight', 8, 12, 0.2, 0);

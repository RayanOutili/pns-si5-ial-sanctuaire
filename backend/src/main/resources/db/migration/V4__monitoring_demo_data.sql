-- profil de démo avec l'eau du bassin des loutres qui doit rester entre 18 et 23 °C
INSERT INTO monitoring.normal_range (subject_type, subject_id, quantity, min_value, max_value)
VALUES ('enclosure', 'bassin-loutres', 'water_temperature', 18, 23);

-- la station climat de l'abri des loutres envoie la température et l'humidité de l'air
-- chaque grandeur est un canal du boîtier h5 avec son identifiant à lui
INSERT INTO registry.sensor (device_id, quantity, subject_type, subject_id, expected_interval_seconds)
VALUES ('h5-t', 'air_temperature', 'enclosure', 'bassin-loutres', 120),
       ('h5-h', 'air_humidity', 'enclosure', 'bassin-loutres', 120);

-- l'abri reste entre 8 et 28 °C et entre 40 et 85 % d'humidité et un écart doit durer 10 minutes
INSERT INTO monitoring.normal_range (subject_type, subject_id, quantity, min_value, max_value, tolerance,
                                     min_duration_seconds)
VALUES ('enclosure', 'bassin-loutres', 'air_temperature', 8, 28, 0.5, 600),
       ('enclosure', 'bassin-loutres', 'air_humidity', 40, 85, 2, 600);

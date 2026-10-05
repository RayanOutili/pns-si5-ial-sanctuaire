-- Données de démonstration : le bassin des loutres et sa sonde de température
INSERT INTO registry.enclosure (id, name, type, capacity)
VALUES ('bassin-loutres', 'Bassin des loutres', 'aquatic', 6);

INSERT INTO registry.sensor (device_id, quantity, subject_type, subject_id)
VALUES ('t7', 'water_temperature', 'enclosure', 'bassin-loutres');

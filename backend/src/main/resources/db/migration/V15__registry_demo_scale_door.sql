-- la balance de la mangeoire pèse Nayla et le capteur de porte surveille le bassin
INSERT INTO registry.sensor (device_id, quantity, subject_type, subject_id)
VALUES ('b12', 'weight', 'animal', 'nayla'),
       ('p3', 'door_state', 'enclosure', 'bassin-loutres');

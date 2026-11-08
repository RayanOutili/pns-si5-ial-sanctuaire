-- chaque loutre porte une balise que capte la passerelle du bassin et Oscar porte aussi un collier GPS
-- la latitude et la longitude sont deux canaux du collier g8
INSERT INTO registry.sensor (device_id, quantity, subject_type, subject_id, expected_interval_seconds)
VALUES ('bl1', 'presence', 'animal', 'nayla', 120),
       ('bl2', 'presence', 'animal', 'oscar', 120),
       ('g8-lat', 'latitude', 'animal', 'oscar', 300),
       ('g8-lon', 'longitude', 'animal', 'oscar', 300);

-- une loutre doit être captée dans son enclos et une absence de plus de 10 minutes ouvre une alerte
INSERT INTO monitoring.normal_range (subject_type, subject_id, quantity, min_value, max_value, tolerance,
                                     min_duration_seconds)
VALUES ('animal', 'nayla', 'presence', 1, 1, 0, 600),
       ('animal', 'oscar', 'presence', 1, 1, 0, 600);

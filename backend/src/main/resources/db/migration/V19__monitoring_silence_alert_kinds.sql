-- deux nouveaux types d'alerte pour la télémétrie muette et pour un capteur muet
ALTER TABLE monitoring.alert DROP CONSTRAINT alert_kind_check;
ALTER TABLE monitoring.alert ADD CONSTRAINT alert_kind_check
    CHECK (kind IN ('OUT_OF_NORMAL_RANGE', 'ON_SITE_CHECK', 'TELEMETRY_SILENT', 'SENSOR_SILENT'));

package sanctuary.backend.monitoring.domain;

/** ce qui a déclenché une alerte et donc ce qu'on attend de l'équipe */
public enum AlertKind {
    // une mesure fiable sort de la plage normale du sujet
    OUT_OF_NORMAL_RANGE,
    // le capteur renvoie une valeur qu'il ne sait pas mesurer donc il faut aller voir sur place
    ON_SITE_CHECK,
    // plus aucun battement de la télémétrie donc plus aucune alerte ne peut arriver
    TELEMETRY_SILENT,
    // un capteur n'a rien envoyé depuis plus de trois fois sa fréquence attendue
    SENSOR_SILENT
}

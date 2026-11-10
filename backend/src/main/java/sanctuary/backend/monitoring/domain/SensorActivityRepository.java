package sanctuary.backend.monitoring.domain;

import java.time.Instant;
import java.util.Map;

/** la date de la dernière mesure reçue de chaque capteur */
public interface SensorActivityRepository {

    // garde la date la plus récente même si deux mesures arrivent dans le désordre
    void recordSeen(String deviceId, Instant at);

    // les capteurs qui n'ont encore jamais rien envoyé n'y figurent pas
    Map<String, Instant> lastSeenBySensor();
}

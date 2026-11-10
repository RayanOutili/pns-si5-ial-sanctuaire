package sanctuary.backend.registry.application;

import java.time.Duration;
import java.time.Instant;

/** ce qu'un autre module a besoin de savoir d'un capteur sans lire la table du Registre */
public record SensorInfo(String deviceId, String quantity, String subjectType, String subjectId,
                         Duration expectedInterval, Instant installedAt) {
}

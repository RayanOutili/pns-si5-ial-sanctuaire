package sanctuary.backend.monitoring.domain;

import java.time.Instant;
import java.util.Optional;

/** le dernier battement de cœur reçu de la télémétrie */
public interface TelemetryHeartbeat {

    void beat(Instant receivedAt);

    // vide tant qu'aucun battement n'est arrivé depuis le démarrage du backend
    Optional<Instant> last();
}

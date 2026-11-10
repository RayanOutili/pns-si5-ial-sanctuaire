package sanctuary.backend.monitoring.infrastructure.memory;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.stereotype.Component;
import sanctuary.backend.monitoring.domain.TelemetryHeartbeat;

/**
 * le dernier battement reste en mémoire car il n'a de sens que pendant que le backend tourne
 * au redémarrage on repart de zéro et le silence se compte depuis le démarrage
 */
@Component
class InMemoryTelemetryHeartbeat implements TelemetryHeartbeat {

    private final AtomicReference<Instant> last = new AtomicReference<>();

    @Override
    public void beat(Instant receivedAt) {
        last.set(receivedAt);
    }

    @Override
    public Optional<Instant> last() {
        return Optional.ofNullable(last.get());
    }
}

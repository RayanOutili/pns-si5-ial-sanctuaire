package sanctuary.backend.monitoring.domain;

import java.util.UUID;

/** une alerte vient de s'ouvrir d'être prise en charge ou de se fermer */
public record AlertChanged(UUID alertId, AlertStatus status) {
}

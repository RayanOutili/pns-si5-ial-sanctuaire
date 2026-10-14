package sanctuary.backend.monitoring.domain;

import java.time.Instant;
import java.util.UUID;

/** événement émis quand une alerte s'ouvre et que Notifications écoutera plus tard */
public record AlertRaised(UUID alertId, Subject subject, String quantity, AlertKind kind, double value,
                          String reason, Instant raisedAt) {

    public static AlertRaised of(Alert alert) {
        return new AlertRaised(alert.id(), alert.subject(), alert.quantity(), alert.kind(), alert.value(),
                alert.reason(), alert.raisedAt());
    }
}

package sanctuary.backend.monitoring.application;

import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.monitoring.domain.TelemetryHeartbeat;

/** ce que les écrans montrent de la télémétrie avec son dernier battement et son éventuel silence */
@Service
public class ViewTelemetryState {

    private final TelemetryHeartbeat heartbeat;
    private final AlertRepository alerts;

    public ViewTelemetryState(TelemetryHeartbeat heartbeat, AlertRepository alerts) {
        this.heartbeat = heartbeat;
        this.alerts = alerts;
    }

    @Transactional(readOnly = true)
    public TelemetryState now() {
        boolean silent = alerts.findActive(Subject.TELEMETRY, Alert.TELEMETRY_QUANTITY, AlertKind.TELEMETRY_SILENT)
                .isPresent();
        return new TelemetryState(heartbeat.last(), silent);
    }

    public record TelemetryState(Optional<Instant> lastBeat, boolean silent) {
    }
}

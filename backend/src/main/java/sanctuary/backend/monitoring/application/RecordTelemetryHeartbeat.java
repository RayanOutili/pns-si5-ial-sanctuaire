package sanctuary.backend.monitoring.application;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import sanctuary.backend.monitoring.domain.TelemetryHeartbeat;

/** on retient quand la télémétrie a donné signe de vie */
@Service
public class RecordTelemetryHeartbeat {

    private final TelemetryHeartbeat heartbeat;
    private final Clock clock;

    @Autowired
    public RecordTelemetryHeartbeat(TelemetryHeartbeat heartbeat) {
        this(heartbeat, Clock.systemUTC());
    }

    public RecordTelemetryHeartbeat(TelemetryHeartbeat heartbeat, Clock clock) {
        this.heartbeat = heartbeat;
        this.clock = clock;
    }

    // on ne se fie pas à la date écrite dans le battement car l'horloge de la télémétrie peut dériver
    public void handle() {
        heartbeat.beat(clock.instant());
    }
}

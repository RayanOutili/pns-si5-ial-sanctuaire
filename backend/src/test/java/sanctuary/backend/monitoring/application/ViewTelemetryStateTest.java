package sanctuary.backend.monitoring.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.TelemetryHeartbeat;

/** l'état montré au front suit le dernier battement et l'alerte de silence */
class ViewTelemetryStateTest {

    private final InMemoryAlerts alerts = new InMemoryAlerts();
    private final LastBeat heartbeat = new LastBeat();
    private final ViewTelemetryState view = new ViewTelemetryState(heartbeat, alerts);

    @Test
    void saysNothingBeforeTheFirstBeat() {
        ViewTelemetryState.TelemetryState state = view.now();

        assertThat(state.lastBeat()).isEmpty();
        assertThat(state.silent()).isFalse();
    }

    @Test
    void givesTheLastBeat() {
        heartbeat.beat(Instant.parse("2026-10-21T09:15:00Z"));

        assertThat(view.now().lastBeat()).contains(Instant.parse("2026-10-21T09:15:00Z"));
    }

    @Test
    void isSilentWhileTheSilenceAlertIsActive() {
        alerts.save(Alert.telemetrySilent(Duration.ofSeconds(93), Instant.parse("2026-10-21T09:15:00Z")));

        assertThat(view.now().silent()).isTrue();
    }

    private static final class LastBeat implements TelemetryHeartbeat {

        private Instant last;

        @Override
        public void beat(Instant receivedAt) {
            last = receivedAt;
        }

        @Override
        public Optional<Instant> last() {
            return Optional.ofNullable(last);
        }
    }
}

package sanctuary.backend.monitoring.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.monitoring.domain.TelemetryHeartbeat;
import sanctuary.backend.support.MutableClock;

/** le cas d'usage avec des dépôts en mémoire et une horloge à la main */
class CheckTelemetrySilenceTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-10-18T10:00:00Z"));
    private final InMemoryAlerts alerts = new InMemoryAlerts();
    private final FakeHeartbeat heartbeat = new FakeHeartbeat();
    private final List<Object> events = new ArrayList<>();
    private final CheckTelemetrySilence check =
            new CheckTelemetrySilence(heartbeat, alerts, events::add, clock, Duration.ofSeconds(90));
    private final RecordTelemetryHeartbeat record = new RecordTelemetryHeartbeat(heartbeat, clock);

    @Test
    void staysQuietWhileBeatsArrive() {
        for (int i = 0; i < 10; i++) {
            clock.advance(Duration.ofSeconds(30));
            record.handle();
            check.run();
        }

        assertThat(alerts.saved).isEmpty();
    }

    @Test
    void raisesAnAlertWhenNoBeatArrivesWithinTheDelay() {
        record.handle();
        clock.advance(Duration.ofSeconds(91));

        check.run();

        assertThat(alerts.saved).singleElement().satisfies(alert -> {
            assertThat(alert.kind()).isEqualTo(AlertKind.TELEMETRY_SILENT);
            assertThat(alert.subject()).isEqualTo(Subject.TELEMETRY);
            assertThat(alert.raisedAt()).isEqualTo(clock.instant());
        });
        assertThat(events).singleElement().isInstanceOf(AlertRaised.class);
    }

    @Test
    void countsTheSilenceFromStartupWhenNoBeatEverCame() {
        clock.advance(Duration.ofSeconds(89));
        check.run();
        assertThat(alerts.saved).isEmpty();

        clock.advance(Duration.ofSeconds(2));
        check.run();
        assertThat(alerts.saved).hasSize(1);
    }

    @Test
    void doesNotOpenASecondAlertWhileTheFirstIsActive() {
        clock.advance(Duration.ofMinutes(5));

        check.run();
        clock.advance(Duration.ofMinutes(5));
        check.run();

        assertThat(alerts.saved).hasSize(1);
        assertThat(events).hasSize(1);
    }

    @Test
    void resolvesByItselfWhenBeatsResume() {
        clock.advance(Duration.ofMinutes(5));
        check.run();

        record.handle();
        clock.advance(Duration.ofSeconds(10));
        check.run();

        assertThat(alerts.saved).singleElement().satisfies(alert -> {
            assertThat(alert.status()).isEqualTo(AlertStatus.RESOLVED);
            assertThat(alert.resolvedAt()).isEqualTo(clock.instant());
        });
    }

    @Test
    void resolvesAlsoAnAlertSomeoneAlreadyTookCareOf() {
        clock.advance(Duration.ofMinutes(5));
        check.run();
        alerts.saved.get(0).acknowledge("camille", clock.instant());

        record.handle();
        check.run();

        assertThat(alerts.saved.get(0).status()).isEqualTo(AlertStatus.RESOLVED);
    }

    @Test
    void opensANewAlertIfTheSilenceComesBack() {
        clock.advance(Duration.ofMinutes(5));
        check.run();
        record.handle();
        check.run();

        clock.advance(Duration.ofMinutes(5));
        check.run();

        assertThat(alerts.saved).hasSize(2);
        assertThat(alerts.saved).extracting(Alert::status)
                .containsExactlyInAnyOrder(AlertStatus.RESOLVED, AlertStatus.OPEN);
    }

    private static class FakeHeartbeat implements TelemetryHeartbeat {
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

package sanctuary.backend.monitoring.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.SensorActivityRepository;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.registry.application.RegistryDirectory;
import sanctuary.backend.registry.application.SensorInfo;
import sanctuary.backend.support.MutableClock;

/** le cas d'usage avec des dépôts simulés et une horloge à la main */
class CheckSensorSilenceTest {

    private static final Instant START = Instant.parse("2026-10-18T10:00:00Z");

    private final MutableClock clock = new MutableClock(START);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final FakeActivity activity = new FakeActivity();
    private final InMemoryAlerts alerts = new InMemoryAlerts();
    private final List<Object> events = new ArrayList<>();
    private final CheckSensorSilence check = new CheckSensorSilence(registry, activity, alerts, events::add, clock, 3);
    private final RecordSensorActivity record = new RecordSensorActivity(activity, clock);

    // une sonde qui envoie toutes les 30 secondes installée au démarrage du test
    private final SensorInfo probe = new SensorInfo("t7", "water_temperature", "enclosure", "bassin-loutres",
            Duration.ofSeconds(30), START);

    private void installed(SensorInfo... sensors) {
        when(registry.sensors()).thenReturn(List.of(sensors));
    }

    @Test
    void staysQuietWhileTheSensorKeepsSending() {
        installed(probe);

        for (int i = 0; i < 20; i++) {
            clock.advance(Duration.ofSeconds(30));
            record.handle("t7");
            check.run();
        }

        assertThat(alerts.saved).isEmpty();
    }

    @Test
    void raisesAnAlertAfterThreeTimesTheExpectedInterval() {
        installed(probe);
        record.handle("t7");

        clock.advance(Duration.ofSeconds(90));
        check.run();
        assertThat(alerts.saved).isEmpty();

        clock.advance(Duration.ofSeconds(1));
        check.run();
        assertThat(alerts.saved).singleElement().satisfies(alert -> {
            assertThat(alert.kind()).isEqualTo(AlertKind.SENSOR_SILENT);
            assertThat(alert.subject()).isEqualTo(new Subject("sensor", "t7"));
            assertThat(alert.quantity()).isEqualTo("water_temperature");
        });
        assertThat(events).singleElement().isInstanceOf(AlertRaised.class);
    }

    @Test
    void aSensorThatNeverSpokeIsJudgedFromItsInstallation() {
        installed(probe);

        clock.advance(Duration.ofSeconds(89));
        check.run();
        assertThat(alerts.saved).isEmpty();

        clock.advance(Duration.ofSeconds(2));
        check.run();
        assertThat(alerts.saved).hasSize(1);
    }

    @Test
    void aSensorInstalledLaterIsNotJudgedFromTheStartOfTheBackend() {
        clock.advance(Duration.ofHours(1));
        installed(new SensorInfo("t8", "water_temperature", "enclosure", "bassin-loutres",
                Duration.ofSeconds(30), clock.instant()));

        clock.advance(Duration.ofSeconds(60));
        check.run();

        assertThat(alerts.saved).isEmpty();
    }

    @Test
    void eachSensorFollowsItsOwnFrequency() {
        SensorInfo door = new SensorInfo("p3", "door_state", "enclosure", "bassin-loutres",
                Duration.ofHours(24), START);
        installed(probe, door);

        clock.advance(Duration.ofMinutes(10));
        check.run();

        assertThat(alerts.saved).singleElement().extracting(a -> a.subject().id()).isEqualTo("t7");
    }

    @Test
    void oneActiveAlertPerSensor() {
        installed(probe);
        clock.advance(Duration.ofMinutes(10));

        check.run();
        clock.advance(Duration.ofMinutes(10));
        check.run();

        assertThat(alerts.saved).hasSize(1);
        assertThat(events).hasSize(1);
    }

    @Test
    void resolvesByItselfWhenTheSensorSpeaksAgain() {
        installed(probe);
        clock.advance(Duration.ofMinutes(10));
        check.run();

        record.handle("t7");
        clock.advance(Duration.ofSeconds(15));
        check.run();

        assertThat(alerts.saved).singleElement().satisfies(alert -> {
            assertThat(alert.status()).isEqualTo(AlertStatus.RESOLVED);
            assertThat(alert.resolvedAt()).isEqualTo(clock.instant());
        });
    }

    @Test
    void aSilentSensorDoesNotHideAnotherOne() {
        SensorInfo scale = new SensorInfo("b12", "weight", "animal", "nayla", Duration.ofSeconds(60), START);
        installed(probe, scale);
        clock.advance(Duration.ofMinutes(5));
        record.handle("b12");

        check.run();

        assertThat(alerts.saved).singleElement().extracting(a -> a.subject().id()).isEqualTo("t7");
    }

    @Test
    void doesNotFloodWhileTheTelemetryIsSilent() {
        installed(probe);
        clock.advance(Duration.ofMinutes(10));
        alerts.save(Alert.telemetrySilent(Duration.ofMinutes(5), clock.instant()));

        check.run();

        assertThat(alerts.ofKind(AlertKind.SENSOR_SILENT)).isEmpty();
    }

    @Test
    void givesSensorsTimeToReportAfterTheTelemetryIsBack() {
        installed(probe);
        clock.advance(Duration.ofMinutes(10));
        Alert telemetry = Alert.telemetrySilent(Duration.ofMinutes(5), clock.instant());
        alerts.save(telemetry);
        check.run();

        clock.advance(Duration.ofSeconds(10));
        telemetry.resolve(clock.instant());
        check.run();
        assertThat(alerts.ofKind(AlertKind.SENSOR_SILENT)).isEmpty();

        clock.advance(Duration.ofSeconds(60));
        check.run();
        assertThat(alerts.ofKind(AlertKind.SENSOR_SILENT)).isEmpty();

        clock.advance(Duration.ofSeconds(40));
        check.run();
        assertThat(alerts.ofKind(AlertKind.SENSOR_SILENT)).hasSize(1);
    }

    @Test
    void closesTheAlertOfASensorThatWasRemoved() {
        installed(probe);
        clock.advance(Duration.ofMinutes(10));
        check.run();

        installed();
        check.run();

        assertThat(alerts.saved).singleElement().extracting(Alert::status).isEqualTo(AlertStatus.RESOLVED);
    }

    @Test
    void recordingKeepsTheMostRecentDate() {
        record.handle("t7");
        Instant first = clock.instant();
        activity.recordSeen("t7", first.minusSeconds(100));

        assertThat(activity.lastSeenBySensor()).containsEntry("t7", first);
    }

    private static class FakeActivity implements SensorActivityRepository {
        private final Map<String, Instant> seen = new HashMap<>();

        @Override
        public void recordSeen(String deviceId, Instant at) {
            seen.merge(deviceId, at, (old, now) -> now.isAfter(old) ? now : old);
        }

        @Override
        public Map<String, Instant> lastSeenBySensor() {
            return Map.copyOf(seen);
        }
    }
}

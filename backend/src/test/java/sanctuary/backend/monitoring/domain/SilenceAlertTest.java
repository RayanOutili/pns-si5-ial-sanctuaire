package sanctuary.backend.monitoring.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** les alertes de silence ont leur propre sujet et ne touchent pas au contrat des mesures */
class SilenceAlertTest {

    private final Instant now = Instant.parse("2026-10-18T10:00:00Z");

    @Test
    void telemetryAlertConcernsTheServiceAndNotAnAnimalOrAnEnclosure() {
        Alert alert = Alert.telemetrySilent(Duration.ofSeconds(130), now);

        assertThat(alert.subject()).isEqualTo(new Subject("service", "telemetrie"));
        assertThat(alert.kind()).isEqualTo(AlertKind.TELEMETRY_SILENT);
        assertThat(alert.status()).isEqualTo(AlertStatus.OPEN);
        assertThat(alert.value()).isEqualTo(130);
        assertThat(alert.unit()).isEqualTo("s");
        assertThat(alert.reason()).isEqualTo("aucun battement de la télémétrie depuis 2 min 10 s");
    }

    @Test
    void sensorAlertConcernsTheSensorItself() {
        Alert alert = Alert.sensorSilent("t7", "water_temperature", Duration.ofSeconds(95),
                Duration.ofSeconds(30), now);

        assertThat(alert.subject()).isEqualTo(new Subject("sensor", "t7"));
        assertThat(alert.quantity()).isEqualTo("water_temperature");
        assertThat(alert.kind()).isEqualTo(AlertKind.SENSOR_SILENT);
        assertThat(alert.reason()).isEqualTo("le capteur t7 n'a rien envoyé depuis 1 min 35 s"
                + " alors qu'il envoie normalement toutes les 30 s");
    }

    @Test
    void aSilenceAlertClosesByItselfLikeAnyOther() {
        Alert alert = Alert.telemetrySilent(Duration.ofMinutes(2), now);

        alert.resolve(now.plusSeconds(40));

        assertThat(alert.status()).isEqualTo(AlertStatus.RESOLVED);
        assertThat(alert.isActive()).isFalse();
    }

    @Test
    void describesDurationsForHumans() {
        assertThat(Alert.describe(Duration.ofSeconds(45))).isEqualTo("45 s");
        assertThat(Alert.describe(Duration.ofMinutes(5))).isEqualTo("5 min");
        assertThat(Alert.describe(Duration.ofSeconds(3725))).isEqualTo("1 h 2 min 5 s");
        assertThat(Alert.describe(Duration.ofHours(24))).isEqualTo("24 h");
    }
}

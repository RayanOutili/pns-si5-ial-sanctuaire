package sanctuary.backend.monitoring.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** les deux façons d'ouvrir une alerte */
class AlertTest {

    private final Subject otterPool = new Subject("enclosure", "bassin-loutres");
    private final Measurement boiling =
            new Measurement(otterPool, "water_temperature", 150, "°C", Instant.parse("2026-10-09T18:00:00Z"));

    @Test
    void opensOnSiteCheckWithTheSensorReason() {
        Alert alert = Alert.onSiteCheck(boiling, "150 °C hors de la plage de mesure du capteur t7");

        assertThat(alert.kind()).isEqualTo(AlertKind.ON_SITE_CHECK);
        assertThat(alert.status()).isEqualTo(AlertStatus.OPEN);
        assertThat(alert.reason()).contains("hors de la plage de mesure");
        assertThat(alert.value()).isEqualTo(150);
    }

    @Test
    void thresholdAlertKeepsItsOwnKind() {
        Alert alert = Alert.raise(boiling, new NormalRange(18, 23));

        assertThat(alert.kind()).isEqualTo(AlertKind.OUT_OF_NORMAL_RANGE);
    }

    @Test
    void remembersWhoTookCareOfIt() {
        Alert alert = Alert.onSiteCheck(boiling, "hors de la plage du capteur");
        Instant at = Instant.parse("2026-10-09T18:05:00Z");

        alert.acknowledge("camille", at);

        assertThat(alert.status()).isEqualTo(AlertStatus.ACKNOWLEDGED);
        assertThat(alert.acknowledgedBy()).isEqualTo("camille");
        assertThat(alert.acknowledgedAt()).isEqualTo(at);
    }

    @Test
    void onSiteCheckIsClosedBySomeone() {
        Alert alert = Alert.onSiteCheck(boiling, "hors de la plage du capteur");

        alert.resolveBy("camille", Instant.parse("2026-10-09T18:30:00Z"));

        assertThat(alert.isActive()).isFalse();
        assertThat(alert.resolvedBy()).isEqualTo("camille");
    }

    @Test
    void anAutomaticResolutionHasNobodyBehindIt() {
        Alert alert = Alert.raise(boiling, new NormalRange(18, 23));

        alert.resolve(Instant.parse("2026-10-09T18:30:00Z"));

        assertThat(alert.resolvedBy()).isNull();
    }

    @Test
    void needsToKnowWhoActs() {
        Alert alert = Alert.onSiteCheck(boiling, "hors de la plage du capteur");

        assertThatThrownBy(() -> alert.acknowledge(" ", Instant.now())).isInstanceOf(IllegalArgumentException.class);
    }
}

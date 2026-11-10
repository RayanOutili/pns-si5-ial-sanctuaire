package sanctuary.backend.registry.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** la fréquence attendue d'un capteur a une valeur par défaut et reste positive */
class SensorTest {

    @Test
    void expectsAMeasureEveryFiveMinutesByDefault() {
        Sensor sensor = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres");

        assertThat(sensor.getExpectedIntervalSeconds()).isEqualTo(300);
    }

    @Test
    void remembersWhenItWasInstalled() {
        Instant before = Instant.now();

        Sensor sensor = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres", 30);

        assertThat(sensor.getInstalledAt()).isBetween(before, Instant.now());
    }

    @Test
    void theFrequencyCanBeChanged() {
        Sensor sensor = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres");

        sensor.expectEvery(30);

        assertThat(sensor.getExpectedIntervalSeconds()).isEqualTo(30);
    }

    @Test
    void refusesAFrequencyBelowOneSecond() {
        assertThatThrownBy(() -> new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres")
                .expectEvery(-5)).isInstanceOf(IllegalArgumentException.class);
    }
}

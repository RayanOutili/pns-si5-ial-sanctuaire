package sanctuary.backend.monitoring.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** on teste le cœur métier sans Spring ni base de données */
class EvaluatorTest {

    private final Subject otterPool = new Subject("enclosure", "bassin-loutres");
    private final MonitoringProfile profile =
            new MonitoringProfile(otterPool, Map.of("water_temperature", new NormalRange(18, 23)));
    private final Evaluator evaluator = new Evaluator();

    private Measurement waterAt(double celsius) {
        return waterAt(celsius, Instant.parse("2026-10-04T12:00:00Z"));
    }

    private Measurement waterAt(double celsius, Instant at) {
        return new Measurement(otterPool, "water_temperature", celsius, "°C", at);
    }

    // un bassin qui tolère un demi-degré et attend dix minutes hors plage avant d'alerter
    private final MonitoringProfile patientProfile = new MonitoringProfile(otterPool,
            Map.of("water_temperature", new NormalRange(18, 23, 0.5, Duration.ofMinutes(10))));

    @Test
    void raisesAlertWhenValueLeavesNormalRange() {
        Evaluation evaluation = evaluator.evaluate(profile, waterAt(24.8), Optional.empty(), Optional.empty());

        assertThat(evaluation).isInstanceOf(Evaluation.RaiseAlert.class);
        Alert alert = ((Evaluation.RaiseAlert) evaluation).alert();
        assertThat(alert.status()).isEqualTo(AlertStatus.OPEN);
        assertThat(alert.reason()).isEqualTo("24,8 °C, au-dessus de 23,0 °C");
    }

    @Test
    void doesNotDuplicateAnActiveAlert() {
        Alert active = Alert.raise(waterAt(24.8), new NormalRange(18, 23));

        Evaluation evaluation = evaluator.evaluate(profile, waterAt(25.1), Optional.of(active), Optional.empty());

        assertThat(evaluation).isInstanceOf(Evaluation.NothingToDo.class);
    }

    @Test
    void resolvesAlertWhenValueIsBackToNormal() {
        Alert active = Alert.raise(waterAt(24.8), new NormalRange(18, 23));

        Evaluation evaluation = evaluator.evaluate(profile, waterAt(21.0), Optional.of(active), Optional.empty());

        assertThat(evaluation).isEqualTo(new Evaluation.ResolveAlert(active));
    }

    @Test
    void doesNothingForNormalValue() {
        assertThat(evaluator.evaluate(profile, waterAt(20.5), Optional.empty(), Optional.empty()))
                .isInstanceOf(Evaluation.NothingToDo.class);
    }

    @Test
    void ignoresQuantityWithoutRule() {
        Measurement weight = new Measurement(otterPool, "weight", 12, "kg", Instant.now());

        assertThat(evaluator.evaluate(profile, weight, Optional.empty(), Optional.empty()))
                .isInstanceOf(Evaluation.NothingToDo.class);
    }

    @Test
    void describesValueBelowRange() {
        assertThat(new NormalRange(18, 23).describeOutOfRange(16.2, "°C"))
                .isEqualTo("16,2 °C, en dessous de 18,0 °C");
    }

    @Test
    void rejectsInvertedRange() {
        assertThatThrownBy(() -> new NormalRange(23, 18)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void followsAlertLifecycle() {
        Alert alert = Alert.raise(waterAt(24.8), new NormalRange(18, 23));

        alert.acknowledge("camille", Instant.parse("2026-10-04T12:05:00Z"));
        assertThat(alert.status()).isEqualTo(AlertStatus.ACKNOWLEDGED);

        alert.resolve(Instant.parse("2026-10-04T12:30:00Z"));
        assertThat(alert.isActive()).isFalse();
        assertThatThrownBy(() -> alert.acknowledge("camille", Instant.now()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void keepsTheAlertOpenJustBelowTheThreshold() {
        Alert active = Alert.raise(waterAt(24.8), new NormalRange(18, 23));

        assertThat(evaluator.evaluate(patientProfile, waterAt(22.8), Optional.of(active), Optional.empty()))
                .isInstanceOf(Evaluation.NothingToDo.class);
        assertThat(evaluator.evaluate(patientProfile, waterAt(22.4), Optional.of(active), Optional.empty()))
                .isEqualTo(new Evaluation.ResolveAlert(active));
    }

    @Test
    void waitsTheMinimumDurationBeforeRaising() {
        Instant first = Instant.parse("2026-10-04T12:00:00Z");

        Evaluation start = evaluator.evaluate(patientProfile, waterAt(24, first), Optional.empty(), Optional.empty());
        assertThat(start).isEqualTo(new Evaluation.StartBreach(new Breach(otterPool, "water_temperature", first, 24, "°C")));

        Optional<Breach> breach = Optional.of(new Breach(otterPool, "water_temperature", first, 24, "°C"));
        assertThat(evaluator.evaluate(patientProfile, waterAt(24, first.plusSeconds(300)), Optional.empty(), breach))
                .isInstanceOf(Evaluation.NothingToDo.class);
        assertThat(evaluator.evaluate(patientProfile, waterAt(24, first.plusSeconds(600)), Optional.empty(), breach))
                .isInstanceOf(Evaluation.RaiseAlert.class);
    }

    @Test
    void forgetsAShortBreach() {
        Optional<Breach> breach = Optional.of(new Breach(otterPool, "water_temperature", Instant.now(), 24, "°C"));

        assertThat(evaluator.evaluate(patientProfile, waterAt(21), Optional.empty(), breach))
                .isInstanceOf(Evaluation.ClearBreach.class);
    }

    @Test
    void refusesAToleranceThatLeavesNoNormalRange() {
        assertThatThrownBy(() -> new NormalRange(18, 23, 3, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

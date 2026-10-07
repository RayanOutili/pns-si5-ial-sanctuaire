package sanctuary.backend.monitoring.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
        return new Measurement(otterPool, "water_temperature", celsius, "°C", Instant.parse("2026-10-04T12:00:00Z"));
    }

    @Test
    void raisesAlertWhenValueLeavesNormalRange() {
        Evaluation evaluation = evaluator.evaluate(profile, waterAt(24.8), Optional.empty());

        assertThat(evaluation).isInstanceOf(Evaluation.RaiseAlert.class);
        Alert alert = ((Evaluation.RaiseAlert) evaluation).alert();
        assertThat(alert.status()).isEqualTo(AlertStatus.OPEN);
        assertThat(alert.reason()).isEqualTo("24,8 °C, au-dessus de 23,0 °C");
    }

    @Test
    void doesNotDuplicateAnActiveAlert() {
        Alert active = Alert.raise(waterAt(24.8), new NormalRange(18, 23));

        Evaluation evaluation = evaluator.evaluate(profile, waterAt(25.1), Optional.of(active));

        assertThat(evaluation).isInstanceOf(Evaluation.NothingToDo.class);
    }

    @Test
    void resolvesAlertWhenValueIsBackToNormal() {
        Alert active = Alert.raise(waterAt(24.8), new NormalRange(18, 23));

        Evaluation evaluation = evaluator.evaluate(profile, waterAt(21.0), Optional.of(active));

        assertThat(evaluation).isEqualTo(new Evaluation.ResolveAlert(active));
    }

    @Test
    void doesNothingForNormalValue() {
        assertThat(evaluator.evaluate(profile, waterAt(20.5), Optional.empty()))
                .isInstanceOf(Evaluation.NothingToDo.class);
    }

    @Test
    void ignoresQuantityWithoutRule() {
        Measurement weight = new Measurement(otterPool, "weight", 12, "kg", Instant.now());

        assertThat(evaluator.evaluate(profile, weight, Optional.empty()))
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

        alert.acknowledge();
        assertThat(alert.status()).isEqualTo(AlertStatus.ACKNOWLEDGED);

        alert.resolve(Instant.parse("2026-10-04T12:30:00Z"));
        assertThat(alert.isActive()).isFalse();
        assertThatThrownBy(alert::acknowledge).isInstanceOf(IllegalStateException.class);
    }
}

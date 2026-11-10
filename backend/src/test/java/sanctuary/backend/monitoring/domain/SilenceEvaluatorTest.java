package sanctuary.backend.monitoring.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import sanctuary.backend.support.MutableClock;

/** l'évaluation du silence en domaine pur avec une horloge qu'on fait avancer à la main */
class SilenceEvaluatorTest {

    private static final Instant START = Instant.parse("2026-10-18T10:00:00Z");
    private static final Duration ALLOWED = Duration.ofSeconds(90);

    private final MutableClock clock = new MutableClock(START);
    private final SilenceEvaluator evaluator = new SilenceEvaluator(clock);

    @Test
    void doesNothingWhileTheSenderIsWithinItsDelay() {
        clock.advance(Duration.ofSeconds(60));

        assertThat(evaluator.decide(START, ALLOWED, false)).isInstanceOf(SilenceDecision.NothingToDo.class);
    }

    @Test
    void exactlyTheAllowedDelayIsStillNormal() {
        clock.advance(ALLOWED);

        assertThat(evaluator.decide(START, ALLOWED, false)).isInstanceOf(SilenceDecision.NothingToDo.class);
    }

    @Test
    void raisesAnAlertOnceTheDelayIsExceeded() {
        clock.advance(ALLOWED.plusSeconds(1));

        assertThat(evaluator.decide(START, ALLOWED, false))
                .isEqualTo(new SilenceDecision.RaiseAlert(Duration.ofSeconds(91)));
    }

    @Test
    void doesNotRaiseASecondAlertWhileOneIsActive() {
        clock.advance(Duration.ofMinutes(10));

        assertThat(evaluator.decide(START, ALLOWED, true)).isInstanceOf(SilenceDecision.NothingToDo.class);
    }

    @Test
    void resolvesTheActiveAlertWhenTheSenderIsBack() {
        clock.advance(Duration.ofMinutes(10));
        Instant lastSign = clock.instant().minusSeconds(5);

        assertThat(evaluator.decide(lastSign, ALLOWED, true)).isInstanceOf(SilenceDecision.ResolveAlert.class);
    }

    @Test
    void aSignInTheFutureIsNotSilence() {
        assertThat(evaluator.decide(START.plusSeconds(30), ALLOWED, false))
                .isInstanceOf(SilenceDecision.NothingToDo.class);
    }
}

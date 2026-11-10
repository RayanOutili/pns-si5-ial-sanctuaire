package sanctuary.backend.monitoring.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** dit si un émetteur se tait trop longtemps selon l'horloge qu'on lui donne */
public class SilenceEvaluator {

    private final Clock clock;

    public SilenceEvaluator(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    // le silence doit dépasser le délai autorisé pour compter et pile le délai reste encore normal
    public SilenceDecision decide(Instant lastSign, Duration allowedSilence, boolean alertActive) {
        Duration silentFor = Duration.between(lastSign, clock.instant());
        boolean tooQuiet = silentFor.compareTo(allowedSilence) > 0;
        if (tooQuiet && !alertActive) {
            return new SilenceDecision.RaiseAlert(silentFor);
        }
        if (!tooQuiet && alertActive) {
            return new SilenceDecision.ResolveAlert();
        }
        return new SilenceDecision.NothingToDo();
    }
}

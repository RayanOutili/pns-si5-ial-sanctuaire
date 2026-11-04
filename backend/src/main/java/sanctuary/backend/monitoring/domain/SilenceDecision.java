package sanctuary.backend.monitoring.domain;

import java.time.Duration;

/** ce que l'évaluateur décide pour un émetteur qui doit donner signe de vie */
public sealed interface SilenceDecision {

    // l'émetteur se tait depuis trop longtemps et aucune alerte n'est ouverte
    record RaiseAlert(Duration silentFor) implements SilenceDecision {
    }

    // l'émetteur est revenu donc l'alerte ouverte se ferme toute seule
    record ResolveAlert() implements SilenceDecision {
    }

    record NothingToDo() implements SilenceDecision {
    }
}

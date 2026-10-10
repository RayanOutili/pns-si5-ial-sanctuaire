package sanctuary.backend.monitoring.domain;

/** ce que l'évaluateur décide de faire pour une mesure */
public sealed interface Evaluation {

    record RaiseAlert(Alert alert) implements Evaluation {
    }

    record ResolveAlert(Alert alert) implements Evaluation {
    }

    // la valeur vient de sortir de la plage et on attend la durée minimale
    record StartBreach(Breach breach) implements Evaluation {
    }

    // la valeur est revenue dans la plage avant la durée minimale
    record ClearBreach() implements Evaluation {
    }

    record NothingToDo() implements Evaluation {
    }
}

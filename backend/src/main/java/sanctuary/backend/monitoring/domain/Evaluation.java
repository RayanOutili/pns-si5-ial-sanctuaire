package sanctuary.backend.monitoring.domain;

/** ce que l'évaluateur décide de faire pour une mesure */
public sealed interface Evaluation {

    record RaiseAlert(Alert alert) implements Evaluation {
    }

    record ResolveAlert(Alert alert) implements Evaluation {
    }

    record NothingToDo() implements Evaluation {
    }
}

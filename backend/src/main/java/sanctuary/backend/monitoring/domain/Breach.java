package sanctuary.backend.monitoring.domain;

import java.time.Instant;
import java.util.Objects;

/** une grandeur hors plage depuis un instant mais pas encore assez longtemps pour ouvrir une alerte */
public record Breach(Subject subject, String quantity, Instant since) {

    public Breach {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(since, "since");
    }
}

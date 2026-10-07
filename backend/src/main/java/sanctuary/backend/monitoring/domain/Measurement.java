package sanctuary.backend.monitoring.domain;

import java.time.Instant;
import java.util.Objects;

/** une valeur datée avec son unité pour un sujet */
public record Measurement(Subject subject, String quantity, double value, String unit, Instant recordedAt) {

    public Measurement {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(recordedAt, "recordedAt");
    }
}

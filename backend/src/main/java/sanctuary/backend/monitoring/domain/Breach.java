package sanctuary.backend.monitoring.domain;

import java.time.Instant;
import java.util.Objects;

/**
 * une grandeur hors plage depuis un instant mais pas encore assez longtemps pour ouvrir une alerte
 * on garde la valeur car un capteur à événements comme une porte ne renverra rien tant qu'elle reste ouverte
 */
public record Breach(Subject subject, String quantity, Instant since, double value, String unit) {

    public Breach {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(since, "since");
        Objects.requireNonNull(unit, "unit");
    }

    public static Breach startedBy(Measurement measurement) {
        return new Breach(measurement.subject(), measurement.quantity(), measurement.recordedAt(),
                measurement.value(), measurement.unit());
    }

    // le dépassement a duré au moins la durée permise par la plage
    public boolean isOverdue(NormalRange range, Instant now) {
        return !now.isBefore(since.plus(range.minDuration()));
    }
}

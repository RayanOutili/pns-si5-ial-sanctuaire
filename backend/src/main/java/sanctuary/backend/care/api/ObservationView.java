package sanctuary.backend.care.api;

import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.care.domain.Observation;

/** Représentation d'une observation renvoyée par l'API */
public record ObservationView(
        UUID id,
        String animalId,
        String author,
        String keeperId,
        String type,
        String text,
        String content,
        Instant observedAt,
        Instant recordedAt,
        boolean flagged
) {
    public static ObservationView of(Observation o) {
        return new ObservationView(
                o.id(),
                o.animalId(),
                o.keeperId(),
                o.keeperId(),
                o.type().name(),
                o.content(),
                o.content(),
                o.recordedAt(),
                o.recordedAt(),
                o.isFlagged()
        );
    }
}

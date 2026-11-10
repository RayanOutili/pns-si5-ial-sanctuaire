package sanctuary.backend.care.api;

import java.time.Instant;

/** Requête de saisie d'une observation par un soigneur */
public record NewObservation(
        String animalId,
        String keeperId,
        String author,
        String type,
        String content,
        String text,
        Instant observedAt,
        boolean flagged
) {
}

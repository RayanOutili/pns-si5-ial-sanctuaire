package sanctuary.backend.care.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Événement de domaine émis lorsqu'une observation est notée par un soigneur.
 * Permet d'alimenter le dossier médical du vétérinaire et les notifications.
 */
public record ObservationReported(
        UUID observationId,
        String animalId,
        String keeperId,
        ObservationType type,
        String content,
        boolean flagged,
        Instant recordedAt
) {
}

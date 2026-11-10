package sanctuary.backend.care.domain;

import java.time.Instant;
import java.util.UUID;

/** événement émis quand une observation est signalée et il porte tout ce que le dossier médical doit garder */
public record ObservationFlagged(UUID observationId, String animalId, String author, String text,
                                 Instant observedAt, String flaggedBy, Instant flaggedAt) {

    public static ObservationFlagged of(Observation observation) {
        return new ObservationFlagged(observation.id(), observation.animalId(), observation.author(),
                observation.text(), observation.observedAt(), observation.flaggedBy(), observation.flaggedAt());
    }
}

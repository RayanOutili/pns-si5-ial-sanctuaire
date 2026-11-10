package sanctuary.backend.medical.api;

import java.time.Instant;
import sanctuary.backend.medical.domain.FlaggedObservation;

public record FlaggedObservationView(
        String observationId,
        String author,
        String text,
        Instant observedAt
) {
    public static FlaggedObservationView of(FlaggedObservation o) {
        return new FlaggedObservationView(
                o.getObservationId().toString(),
                o.getAuthor(),
                o.getText(),
                o.getObservedAt()
        );
    }
}

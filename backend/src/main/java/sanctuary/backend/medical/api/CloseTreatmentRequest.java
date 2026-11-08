package sanctuary.backend.medical.api;

import java.time.LocalDate;

/** Requête de clôture d'un traitement */
public record CloseTreatmentRequest(
        String by,
        LocalDate endDate
) {
}

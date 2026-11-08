package sanctuary.backend.medical.api;

import java.time.LocalDate;
import java.util.UUID;

/** Requête de prescription d'un traitement */
public record NewTreatment(
        String prescribedBy,
        String name,
        String dosage,
        UUID consultationId,
        LocalDate startDate,
        LocalDate plannedEndDate
) {
}

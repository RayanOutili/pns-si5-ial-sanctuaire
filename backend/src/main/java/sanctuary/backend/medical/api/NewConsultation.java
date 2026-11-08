package sanctuary.backend.medical.api;

import java.time.Instant;

/** Requête de saisie d'une consultation vétérinaire */
public record NewConsultation(
        String veterinarian,
        String diagnosis,
        String notes,
        Instant consultedAt
) {
}

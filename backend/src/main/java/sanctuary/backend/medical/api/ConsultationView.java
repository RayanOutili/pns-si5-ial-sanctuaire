package sanctuary.backend.medical.api;

import java.time.Instant;
import sanctuary.backend.medical.domain.Consultation;

/** Représentation d'une consultation renvoyée par l'API */
public record ConsultationView(
        String id,
        String veterinarian,
        String diagnosis,
        String notes,
        Instant consultedAt
) {
    public static ConsultationView of(Consultation c) {
        return new ConsultationView(
                c.getId().toString(),
                c.getVeterinarian(),
                c.getDiagnosis(),
                c.getNotes(),
                c.getConsultedAt()
        );
    }
}

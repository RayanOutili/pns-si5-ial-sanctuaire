package sanctuary.backend.medical.api;

import java.time.LocalDate;
import sanctuary.backend.medical.domain.Treatment;

/** Représentation d'un traitement renvoyé par l'API */
public record TreatmentView(
        String id,
        String prescribedBy,
        String name,
        String dosage,
        String consultationId,
        LocalDate startDate,
        LocalDate plannedEndDate,
        boolean closed,
        LocalDate endDate
) {
    public static TreatmentView of(Treatment t) {
        return new TreatmentView(
                t.getId().toString(),
                t.getPrescribedBy(),
                t.getName(),
                t.getDosage(),
                t.getConsultationId() != null ? t.getConsultationId().toString() : null,
                t.getStartDate(),
                t.getPlannedEndDate(),
                t.isClosed(),
                t.getEndDate()
        );
    }
}

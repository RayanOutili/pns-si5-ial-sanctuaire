package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * un traitement prescrit avec ses dates de début et de fin prévue
 * il reste actif jusqu'à ce qu'un vétérinaire le clôture et il ne se clôture qu'une fois
 */
public class Treatment {

    private final UUID id;
    private final String prescribedBy;
    private final String name;
    // facultatifs
    private final String dosage;
    private final UUID consultationId;
    private final LocalDate startDate;
    private final LocalDate plannedEndDate;
    // remplis ensemble à la clôture
    private LocalDate endDate;
    private String closedBy;
    private Instant closedAt;

    public Treatment(UUID id, String prescribedBy, String name, String dosage, UUID consultationId,
                     LocalDate startDate, LocalDate plannedEndDate, LocalDate endDate, String closedBy,
                     Instant closedAt) {
        this.id = Checks.present(id, "l'identifiant du traitement est obligatoire");
        this.prescribedBy = Checks.text(prescribedBy, "un traitement a un vétérinaire qui le prescrit");
        this.name = Checks.text(name, "le nom du traitement est obligatoire");
        this.dosage = dosage == null || dosage.isBlank() ? null : dosage.strip();
        this.consultationId = consultationId;
        this.startDate = Checks.present(startDate, "la date de début du traitement est obligatoire");
        if (plannedEndDate != null && plannedEndDate.isBefore(startDate)) {
            throw new IllegalArgumentException("un traitement ne peut pas se terminer avant son début");
        }
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("un traitement ne peut pas se terminer avant son début");
        }
        this.plannedEndDate = plannedEndDate;
        this.endDate = endDate;
        this.closedBy = closedBy;
        this.closedAt = closedAt;
    }

    public static Treatment start(String prescribedBy, String name, String dosage, UUID consultationId,
                                  LocalDate startDate, LocalDate plannedEndDate) {
        return new Treatment(UUID.randomUUID(), prescribedBy, name, dosage, consultationId, startDate,
                plannedEndDate, null, null, null);
    }

    // le vétérinaire dit jusqu'à quel jour le traitement a duré
    public void close(String by, LocalDate endDate, Instant at) {
        if (isClosed()) {
            throw new IllegalStateException("le traitement est déjà clôturé");
        }
        String someone = Checks.text(by, "il faut dire qui clôture le traitement");
        LocalDate end = Checks.present(endDate, "la date de fin du traitement est obligatoire");
        if (end.isBefore(startDate)) {
            throw new IllegalArgumentException("un traitement ne peut pas se terminer avant son début");
        }
        this.endDate = end;
        this.closedBy = someone;
        this.closedAt = Checks.present(at, "la date de la clôture est obligatoire");
    }

    public boolean isClosed() {
        return closedAt != null;
    }

    public UUID id() {
        return id;
    }

    public String prescribedBy() {
        return prescribedBy;
    }

    public String name() {
        return name;
    }

    public String dosage() {
        return dosage;
    }

    public UUID consultationId() {
        return consultationId;
    }

    public LocalDate startDate() {
        return startDate;
    }

    public LocalDate plannedEndDate() {
        return plannedEndDate;
    }

    public LocalDate endDate() {
        return endDate;
    }

    public String closedBy() {
        return closedBy;
    }

    public Instant closedAt() {
        return closedAt;
    }
}

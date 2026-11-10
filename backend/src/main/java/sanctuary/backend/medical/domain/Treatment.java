package sanctuary.backend.medical.domain;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/** Entité du domaine représentant un traitement prescrit */
public class Treatment {

    private final UUID id;
    private final String animalId;
    private final String prescribedBy;
    private final String name;
    private final String dosage;
    private final String description;
    private final UUID consultationId;
    private final LocalDate startDate;
    private final LocalDate plannedEndDate;
    private LocalDate endDate;
    private boolean isOngoing;

    public Treatment(UUID id, String animalId, String prescribedBy, String name, String dosage,
                     String description, UUID consultationId, LocalDate startDate,
                     LocalDate plannedEndDate, LocalDate endDate, boolean isOngoing) {
        this.id = id != null ? id : UUID.randomUUID();
        this.animalId = Objects.requireNonNull(animalId, "l'identifiant de l'animal est requis");
        this.prescribedBy = prescribedBy != null && !prescribedBy.isBlank() ? prescribedBy.trim() : "lea";
        this.name = name != null && !name.isBlank() ? name.trim() : (description != null ? description.trim() : "Traitement");
        this.dosage = dosage != null ? dosage.trim() : "";
        this.description = description != null && !description.isBlank()
                ? description.trim()
                : this.name + (this.dosage.isBlank() ? "" : " (" + this.dosage + ")");
        this.consultationId = consultationId;
        this.startDate = startDate != null ? startDate : LocalDate.now();
        this.plannedEndDate = plannedEndDate != null ? plannedEndDate : this.startDate.plusDays(7);
        this.endDate = endDate;
        this.isOngoing = isOngoing;
    }

    public Treatment(String animalId, String description) {
        this(UUID.randomUUID(), animalId, "lea", description, "", description, null,
                LocalDate.now(), LocalDate.now().plusDays(7), null, true);
    }

    public Treatment(String animalId, String description, LocalDate startDate) {
        this(UUID.randomUUID(), animalId, "lea", description, "", description, null,
                startDate, startDate.plusDays(7), null, true);
    }

    public Treatment(String animalId, String prescribedBy, String name, String dosage,
                     UUID consultationId, LocalDate startDate, LocalDate plannedEndDate) {
        this(UUID.randomUUID(), animalId, prescribedBy, name, dosage, name + " (" + dosage + ")",
                consultationId, startDate, plannedEndDate, null, true);
    }

    public void finishTreatment() {
        finishTreatment(LocalDate.now());
    }

    public void finishTreatment(LocalDate date) {
        this.endDate = date != null ? date : LocalDate.now();
        this.isOngoing = false;
    }

    public UUID getId() {
        return id;
    }

    public String getAnimalId() {
        return animalId;
    }

    public String getPrescribedBy() {
        return prescribedBy;
    }

    public String getName() {
        return name;
    }

    public String getDosage() {
        return dosage;
    }

    public String getDescription() {
        return description;
    }

    public UUID getConsultationId() {
        return consultationId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getPlannedEndDate() {
        return plannedEndDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public boolean isOngoing() {
        return isOngoing;
    }

    public Boolean getIsOngoing() {
        return isOngoing;
    }

    public boolean isClosed() {
        return !isOngoing;
    }
}

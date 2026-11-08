package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import sanctuary.backend.medical.domain.Treatment;

@Entity
@Table(schema = "medical", name = "treatment")
public class TreatmentEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id", nullable = false)
    private String animalId;

    @Column(name = "prescribed_by")
    private String prescribedBy;

    @Column(nullable = false)
    private String name;

    @Column
    private String dosage;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "consultation_id")
    private UUID consultationId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "planned_end_date")
    private LocalDate plannedEndDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "is_ongoing", nullable = false)
    private boolean isOngoing;

    protected TreatmentEntity() {
    }

    public TreatmentEntity(UUID id, String animalId, String prescribedBy, String name, String dosage,
                           String description, UUID consultationId, LocalDate startDate,
                           LocalDate plannedEndDate, LocalDate endDate, boolean isOngoing) {
        this.id = id;
        this.animalId = animalId;
        this.prescribedBy = prescribedBy;
        this.name = name;
        this.dosage = dosage;
        this.description = description;
        this.consultationId = consultationId;
        this.startDate = startDate;
        this.plannedEndDate = plannedEndDate;
        this.endDate = endDate;
        this.isOngoing = isOngoing;
    }

    public static TreatmentEntity from(Treatment treatment) {
        return new TreatmentEntity(
                treatment.getId(),
                treatment.getAnimalId(),
                treatment.getPrescribedBy(),
                treatment.getName(),
                treatment.getDosage(),
                treatment.getDescription(),
                treatment.getConsultationId(),
                treatment.getStartDate(),
                treatment.getPlannedEndDate(),
                treatment.getEndDate(),
                treatment.isOngoing()
        );
    }

    public Treatment toDomain() {
        return new Treatment(
                id,
                animalId,
                prescribedBy,
                name,
                dosage,
                description,
                consultationId,
                startDate,
                plannedEndDate,
                endDate,
                isOngoing
        );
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
}

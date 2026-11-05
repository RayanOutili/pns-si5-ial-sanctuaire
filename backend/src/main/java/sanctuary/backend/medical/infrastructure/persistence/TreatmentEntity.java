package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import sanctuary.backend.medical.domain.Treatment;

/** la forme d'un traitement en base que le domaine ne voit jamais */
@Entity
@Table(schema = "medical", name = "treatment")
class TreatmentEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id")
    private String animalId;

    @Column(name = "consultation_id")
    private UUID consultationId;

    @Column(name = "prescribed_by")
    private String prescribedBy;

    private String name;

    private String dosage;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "planned_end_date")
    private LocalDate plannedEndDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "closed_by")
    private String closedBy;

    @Column(name = "closed_at")
    private Instant closedAt;

    protected TreatmentEntity() {

    }

    static TreatmentEntity from(String animalId, Treatment treatment) {
        TreatmentEntity entity = new TreatmentEntity();
        entity.id = treatment.id();
        entity.animalId = animalId;
        entity.consultationId = treatment.consultationId();
        entity.prescribedBy = treatment.prescribedBy();
        entity.name = treatment.name();
        entity.dosage = treatment.dosage();
        entity.startDate = treatment.startDate();
        entity.plannedEndDate = treatment.plannedEndDate();
        entity.endDate = treatment.endDate();
        entity.closedBy = treatment.closedBy();
        entity.closedAt = treatment.closedAt();
        return entity;
    }

    Treatment toDomain() {
        return new Treatment(id, prescribedBy, name, dosage, consultationId, startDate, plannedEndDate, endDate,
                closedBy, closedAt);
    }
}

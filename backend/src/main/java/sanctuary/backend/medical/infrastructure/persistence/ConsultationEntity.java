package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.medical.domain.Consultation;

/** la forme d'une consultation en base que le domaine ne voit jamais */
@Entity
@Table(schema = "medical", name = "consultation")
class ConsultationEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id")
    private String animalId;

    private String veterinarian;

    private String diagnosis;

    private String notes;

    @Column(name = "consulted_at")
    private Instant consultedAt;

    protected ConsultationEntity() {

    }

    static ConsultationEntity from(String animalId, Consultation consultation) {
        ConsultationEntity entity = new ConsultationEntity();
        entity.id = consultation.id();
        entity.animalId = animalId;
        entity.veterinarian = consultation.veterinarian();
        entity.diagnosis = consultation.diagnosis();
        entity.notes = consultation.notes();
        entity.consultedAt = consultation.consultedAt();
        return entity;
    }

    Consultation toDomain() {
        return new Consultation(id, veterinarian, diagnosis, notes, consultedAt);
    }
}

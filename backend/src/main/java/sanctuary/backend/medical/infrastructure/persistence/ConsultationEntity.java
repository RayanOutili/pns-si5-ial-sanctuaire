package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.medical.domain.Consultation;

@Entity
@Table(schema = "medical", name = "consultation")
public class ConsultationEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id", nullable = false)
    private String animalId;

    @Column(name = "veterinarian")
    private String veterinarian;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String diagnosis;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "consulted_at", nullable = false)
    private Instant consultedAt;

    protected ConsultationEntity() {
    }

    public ConsultationEntity(UUID id, String animalId, String veterinarian, String diagnosis, String notes, Instant consultedAt) {
        this.id = id;
        this.animalId = animalId;
        this.veterinarian = veterinarian;
        this.diagnosis = diagnosis;
        this.notes = notes;
        this.consultedAt = consultedAt;
    }

    public static ConsultationEntity from(Consultation consultation) {
        return new ConsultationEntity(
                consultation.getId(),
                consultation.getAnimalId(),
                consultation.getVeterinarian(),
                consultation.getDiagnosis(),
                consultation.getNotes(),
                consultation.getConsultedAt()
        );
    }

    public Consultation toDomain() {
        return new Consultation(
                id,
                animalId,
                veterinarian,
                diagnosis,
                notes,
                consultedAt
        );
    }

    public UUID getId() {
        return id;
    }

    public String getAnimalId() {
        return animalId;
    }

    public String getVeterinarian() {
        return veterinarian;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getNotes() {
        return notes;
    }

    public Instant getConsultedAt() {
        return consultedAt;
    }
}

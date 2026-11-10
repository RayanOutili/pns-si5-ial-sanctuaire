package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

/** la racine du dossier en base dont la version détecte deux écritures en même temps */
@Entity
@Table(schema = "medical", name = "medical_record")
class MedicalRecordEntity {

    @Id
    @Column(name = "animal_id")
    private String animalId;

    @Version
    private Long version;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected MedicalRecordEntity() {

    }

    MedicalRecordEntity(String animalId, Instant updatedAt) {
        this.animalId = animalId;
        this.updatedAt = updatedAt;
    }

    // changer la date suffit à faire monter la version même quand seuls des enfants bougent
    void touch(Instant at) {
        this.updatedAt = at;
    }
}

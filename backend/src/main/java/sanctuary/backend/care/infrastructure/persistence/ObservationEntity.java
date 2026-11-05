package sanctuary.backend.care.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.care.domain.Observation;

/** la forme d'une observation en base que le domaine ne voit jamais */
@Entity
@Table(schema = "care", name = "observation")
class ObservationEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id")
    private String animalId;

    private String author;

    private String content;

    @Column(name = "observed_at")
    private Instant observedAt;

    @Column(name = "flagged_by")
    private String flaggedBy;

    @Column(name = "flagged_at")
    private Instant flaggedAt;

    protected ObservationEntity() {

    }

    static ObservationEntity from(Observation observation) {
        ObservationEntity entity = new ObservationEntity();
        entity.id = observation.id();
        entity.animalId = observation.animalId();
        entity.author = observation.author();
        entity.content = observation.text();
        entity.observedAt = observation.observedAt();
        entity.flaggedBy = observation.flaggedBy();
        entity.flaggedAt = observation.flaggedAt();
        return entity;
    }

    Observation toDomain() {
        return new Observation(id, animalId, author, content, observedAt, flaggedBy, flaggedAt);
    }
}

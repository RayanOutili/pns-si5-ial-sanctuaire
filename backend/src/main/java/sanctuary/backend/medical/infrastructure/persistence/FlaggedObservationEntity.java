package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.medical.domain.FlaggedObservation;

/** la forme d'une observation signalée en base que le domaine ne voit jamais */
@Entity
@Table(schema = "medical", name = "flagged_observation")
class FlaggedObservationEntity {

    @Id
    @Column(name = "observation_id")
    private UUID observationId;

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

    protected FlaggedObservationEntity() {

    }

    static FlaggedObservationEntity from(String animalId, FlaggedObservation observation) {
        FlaggedObservationEntity entity = new FlaggedObservationEntity();
        entity.observationId = observation.observationId();
        entity.animalId = animalId;
        entity.author = observation.author();
        entity.content = observation.text();
        entity.observedAt = observation.observedAt();
        entity.flaggedBy = observation.flaggedBy();
        entity.flaggedAt = observation.flaggedAt();
        return entity;
    }

    FlaggedObservation toDomain() {
        return new FlaggedObservation(observationId, author, content, observedAt, flaggedBy, flaggedAt);
    }
}

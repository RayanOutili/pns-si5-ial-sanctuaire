package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.medical.domain.FlaggedObservation;

@Entity
@Table(schema = "medical", name = "flagged_observation")
public class FlaggedObservationEntity {

    @Id
    private UUID id;

    @Column(name = "observation_id", nullable = false)
    private UUID observationId;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String text;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    protected FlaggedObservationEntity() {
    }

    public FlaggedObservationEntity(UUID id, UUID observationId, String author, String text, Instant observedAt) {
        this.id = id;
        this.observationId = observationId;
        this.author = author;
        this.text = text;
        this.observedAt = observedAt;
    }

    public static FlaggedObservationEntity from(FlaggedObservation o) {
        return new FlaggedObservationEntity(
                o.getId(),
                o.getObservationId(),
                o.getAuthor(),
                o.getText(),
                o.getObservedAt()
        );
    }

    public FlaggedObservation toDomain() {
        return new FlaggedObservation(
                id,
                observationId,
                author,
                text,
                observedAt
        );
    }

    public UUID getId() {
        return id;
    }

    public UUID getObservationId() {
        return observationId;
    }

    public String getAuthor() {
        return author;
    }

    public String getText() {
        return text;
    }

    public Instant getObservedAt() {
        return observedAt;
    }
}

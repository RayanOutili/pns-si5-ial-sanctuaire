package sanctuary.backend.care.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationType;

/** Forme en base de l'observation dans le schéma care */
@Entity
@Table(schema = "care", name = "observation")
public class ObservationEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id", nullable = false)
    private String animalId;

    @Column(name = "keeper_id", nullable = false)
    private String keeperId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ObservationType type;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(nullable = false)
    private boolean flagged;

    protected ObservationEntity() {
    }

    public ObservationEntity(UUID id, String animalId, String keeperId, ObservationType type,
                             String content, Instant recordedAt, boolean flagged) {
        this.id = id;
        this.animalId = animalId;
        this.keeperId = keeperId;
        this.type = type;
        this.content = content;
        this.recordedAt = recordedAt;
        this.flagged = flagged;
    }

    public static ObservationEntity from(Observation observation) {
        return new ObservationEntity(
                observation.id(),
                observation.animalId(),
                observation.keeperId(),
                observation.type(),
                observation.content(),
                observation.recordedAt(),
                observation.isFlagged()
        );
    }

    public Observation toDomain() {
        return new Observation(
                id,
                animalId,
                keeperId,
                type,
                content,
                recordedAt,
                flagged
        );
    }

    public UUID getId() {
        return id;
    }

    public String getAnimalId() {
        return animalId;
    }

    public String getKeeperId() {
        return keeperId;
    }

    public ObservationType getType() {
        return type;
    }

    public String getContent() {
        return content;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public boolean isFlagged() {
        return flagged;
    }
}

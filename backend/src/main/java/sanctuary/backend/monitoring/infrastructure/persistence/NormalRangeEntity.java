package sanctuary.backend.monitoring.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Duration;
import sanctuary.backend.monitoring.domain.NormalRange;
import sanctuary.backend.monitoring.domain.Subject;

/** une ligne par sujet et par grandeur et le profil d'un sujet regroupe ses lignes */
@Entity
@Table(schema = "monitoring", name = "normal_range")
class NormalRangeEntity {

    @EmbeddedId
    private Key key;

    @Column(name = "min_value")
    private double minValue;

    @Column(name = "max_value")
    private double maxValue;

    private double tolerance;

    @Column(name = "min_duration_seconds")
    private int minDurationSeconds;

    protected NormalRangeEntity() {
        // requis par JPA
    }

    static NormalRangeEntity from(Subject subject, String quantity, NormalRange range) {
        NormalRangeEntity entity = new NormalRangeEntity();
        entity.key = new Key(subject.type(), subject.id(), quantity);
        entity.minValue = range.min();
        entity.maxValue = range.max();
        entity.tolerance = range.tolerance();
        entity.minDurationSeconds = Math.toIntExact(range.minDuration().toSeconds());
        return entity;
    }

    String quantity() {
        return key.quantity;
    }

    NormalRange toDomain() {
        return new NormalRange(minValue, maxValue, tolerance, Duration.ofSeconds(minDurationSeconds));
    }

    @Embeddable
    record Key(
            @Column(name = "subject_type") String subjectType,
            @Column(name = "subject_id") String subjectId,
            String quantity) implements Serializable {
    }
}

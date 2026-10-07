package sanctuary.backend.monitoring.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import sanctuary.backend.monitoring.domain.NormalRange;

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

    protected NormalRangeEntity() {
        // requis par JPA
    }

    String quantity() {
        return key.quantity;
    }

    NormalRange toDomain() {
        return new NormalRange(minValue, maxValue);
    }

    @Embeddable
    record Key(
            @Column(name = "subject_type") String subjectType,
            @Column(name = "subject_id") String subjectId,
            String quantity) implements Serializable {
    }
}

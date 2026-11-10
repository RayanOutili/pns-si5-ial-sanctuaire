package sanctuary.backend.monitoring.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import sanctuary.backend.monitoring.domain.Breach;
import sanctuary.backend.monitoring.domain.Subject;

/** la forme d'un dépassement en cours en base */
@Entity
@Table(schema = "monitoring", name = "breach")
class BreachEntity {

    @EmbeddedId
    private NormalRangeEntity.Key key;

    private Instant since;

    @Column(name = "last_value")
    private double value;

    private String unit;

    protected BreachEntity() {
        // requis par JPA
    }

    static BreachEntity from(Breach breach) {
        BreachEntity entity = new BreachEntity();
        entity.key = new NormalRangeEntity.Key(breach.subject().type(), breach.subject().id(), breach.quantity());
        entity.since = breach.since();
        entity.value = breach.value();
        entity.unit = breach.unit();
        return entity;
    }

    Breach toDomain() {
        return new Breach(new Subject(key.subjectType(), key.subjectId()), key.quantity(), since, value, unit);
    }
}

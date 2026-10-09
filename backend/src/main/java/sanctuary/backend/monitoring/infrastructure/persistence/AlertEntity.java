package sanctuary.backend.monitoring.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.Subject;

/** la forme d'une alerte en base que le domaine ne voit jamais */
@Entity
@Table(schema = "monitoring", name = "alert")
class AlertEntity {

    @Id
    private UUID id;

    @Column(name = "subject_type")
    private String subjectType;

    @Column(name = "subject_id")
    private String subjectId;

    private String quantity;

    @Enumerated(EnumType.STRING)
    private AlertKind kind;

    private double value;

    private String unit;

    private String reason;

    @Enumerated(EnumType.STRING)
    private AlertStatus status;

    @Column(name = "raised_at")
    private Instant raisedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    protected AlertEntity() {

    }

    static AlertEntity from(Alert alert) {
        AlertEntity entity = new AlertEntity();
        entity.id = alert.id();
        entity.subjectType = alert.subject().type();
        entity.subjectId = alert.subject().id();
        entity.quantity = alert.quantity();
        entity.kind = alert.kind();
        entity.value = alert.value();
        entity.unit = alert.unit();
        entity.reason = alert.reason();
        entity.status = alert.status();
        entity.raisedAt = alert.raisedAt();
        entity.resolvedAt = alert.resolvedAt();
        return entity;
    }

    Alert toDomain() {
        return new Alert(id, new Subject(subjectType, subjectId), quantity, kind, value, unit, reason,
                raisedAt, status, resolvedAt);
    }
}

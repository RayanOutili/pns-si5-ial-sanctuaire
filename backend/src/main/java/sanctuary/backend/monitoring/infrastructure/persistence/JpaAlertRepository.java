package sanctuary.backend.monitoring.infrastructure.persistence;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.Subject;

/** implémente avec JPA le port défini par le domaine */
@Repository
class JpaAlertRepository implements AlertRepository {

    private final AlertJpaRepository jpa;

    JpaAlertRepository(AlertJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Alert> findActive(Subject subject, String quantity, AlertKind kind) {
        return jpa.findBySubjectTypeAndSubjectIdAndQuantityAndKindAndStatusIn(subject.type(), subject.id(),
                        quantity, kind, EnumSet.of(AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED))
                .map(AlertEntity::toDomain);
    }

    @Override
    public Optional<Alert> findById(UUID id) {
        return jpa.findById(id).map(AlertEntity::toDomain);
    }

    @Override
    public List<Alert> findAllOrderedByMostRecent() {
        return jpa.findAllByOrderByRaisedAtDesc().stream().map(AlertEntity::toDomain).toList();
    }

    @Override
    public void save(Alert alert) {
        jpa.save(AlertEntity.from(alert));
    }
}

package sanctuary.backend.monitoring.infrastructure.persistence;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertChanged;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.Subject;

/** implémente avec JPA le port défini par le domaine */
@Repository
class JpaAlertRepository implements AlertRepository {

    private final AlertJpaRepository jpa;
    private final ApplicationEventPublisher events;

    JpaAlertRepository(AlertJpaRepository jpa, ApplicationEventPublisher events) {
        this.jpa = jpa;
        this.events = events;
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
    public List<Alert> findMatching(Set<Subject> subjects, Set<AlertStatus> statuses) {
        Specification<AlertEntity> filter = (alert, query, where) -> {
            List<Predicate> conditions = new ArrayList<>();
            if (!subjects.isEmpty()) {
                conditions.add(where.or(subjects.stream()
                        .map(subject -> where.and(where.equal(alert.get("subjectType"), subject.type()),
                                where.equal(alert.get("subjectId"), subject.id())))
                        .toArray(Predicate[]::new)));
            }
            if (!statuses.isEmpty()) {
                conditions.add(alert.get("status").in(statuses));
            }
            return where.and(conditions.toArray(Predicate[]::new));
        };
        return jpa.findAll(filter, Sort.by(Sort.Direction.DESC, "raisedAt")).stream()
                .map(AlertEntity::toDomain).toList();
    }

    @Override
    public void save(Alert alert) {
        jpa.save(AlertEntity.from(alert));
        // toute alerte enregistrée a changé donc on prévient les écrans ouverts
        events.publishEvent(new AlertChanged(alert.id(), alert.status()));
    }
}

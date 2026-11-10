package sanctuary.backend.monitoring.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.Subject;

/** dépôt d'alertes en mémoire pour les tests des cas d'usage */
class InMemoryAlerts implements AlertRepository {

    final List<Alert> saved = new ArrayList<>();

    @Override
    public Optional<Alert> findActive(Subject subject, String quantity, AlertKind kind) {
        return saved.stream()
                .filter(a -> a.subject().equals(subject) && a.quantity().equals(quantity) && a.kind() == kind)
                .filter(Alert::isActive)
                .findFirst();
    }

    @Override
    public Optional<Alert> findById(UUID id) {
        return saved.stream().filter(a -> a.id().equals(id)).findFirst();
    }

    @Override
    public List<Alert> findMatching(Set<Subject> subjects, Set<AlertStatus> statuses) {
        return saved.stream()
                .filter(a -> subjects.isEmpty() || subjects.contains(a.subject()))
                .filter(a -> statuses.isEmpty() || statuses.contains(a.status()))
                .toList();
    }

    @Override
    public void save(Alert alert) {
        saved.removeIf(a -> a.id().equals(alert.id()));
        saved.add(alert);
    }

    List<Alert> ofKind(AlertKind kind) {
        return saved.stream().filter(a -> a.kind() == kind).toList();
    }
}

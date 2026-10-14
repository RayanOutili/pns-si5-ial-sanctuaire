package sanctuary.backend.monitoring.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** le domaine dit ce dont il a besoin et l'adaptateur JPA le fournit */
public interface AlertRepository {

    Optional<Alert> findActive(Subject subject, String quantity, AlertKind kind);

    Optional<Alert> findById(UUID id);

    // les alertes de ces sujets et de ces statuts de la plus récente à la plus ancienne
    // un ensemble vide veut dire sans filtre
    List<Alert> findMatching(Set<Subject> subjects, Set<AlertStatus> statuses);

    void save(Alert alert);
}

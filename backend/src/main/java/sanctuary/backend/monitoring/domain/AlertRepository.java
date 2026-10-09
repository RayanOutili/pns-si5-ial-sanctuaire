package sanctuary.backend.monitoring.domain;

import java.util.List;
import java.util.Optional;

/** le domaine dit ce dont il a besoin et l'adaptateur JPA le fournit */
public interface AlertRepository {

    Optional<Alert> findActive(Subject subject, String quantity, AlertKind kind);

    List<Alert> findAllOrderedByMostRecent();

    void save(Alert alert);
}

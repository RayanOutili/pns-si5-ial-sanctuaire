package sanctuary.backend.monitoring.domain;

import java.util.List;
import java.util.Optional;

/** garde les dépassements en cours pour qu'un redémarrage ne remette pas le chrono à zéro */
public interface BreachRepository {

    Optional<Breach> find(Subject subject, String quantity);

    void save(Breach breach);

    void delete(Subject subject, String quantity);

    List<Breach> findAll();
}

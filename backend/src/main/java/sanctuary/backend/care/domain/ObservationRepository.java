package sanctuary.backend.care.domain;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** le domaine dit ce dont il a besoin et l'adaptateur JPA le fournit */
public interface ObservationRepository {

    Optional<Observation> findById(UUID id);

    // les observations de ces animaux sur la période de la plus récente à la plus ancienne
    List<Observation> findByAnimals(Set<String> animalIds, Period period);

    void save(Observation observation);
}

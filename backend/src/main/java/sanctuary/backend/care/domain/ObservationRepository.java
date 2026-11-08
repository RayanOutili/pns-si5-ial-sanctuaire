package sanctuary.backend.care.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** port de persistance pour les observations de soins */
public interface ObservationRepository {

    Observation save(Observation observation);

    Optional<Observation> findById(UUID id);

    List<Observation> findByAnimalId(String animalId);

    List<Observation> findAll();
}

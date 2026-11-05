package sanctuary.backend.medical.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface FlaggedObservationJpaRepository extends JpaRepository<FlaggedObservationEntity, UUID> {

    List<FlaggedObservationEntity> findByAnimalId(String animalId);
}

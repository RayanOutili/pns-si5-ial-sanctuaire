package sanctuary.backend.medical.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TreatmentJpaRepository extends JpaRepository<TreatmentEntity, UUID> {

    List<TreatmentEntity> findByAnimalIdOrderByStartDateDesc(String animalId);

    List<TreatmentEntity> findByAnimalIdAndIsOngoingTrueOrderByStartDateDesc(String animalId);
}

package sanctuary.backend.medical.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface TreatmentJpaRepository extends JpaRepository<TreatmentEntity, UUID> {

    List<TreatmentEntity> findByAnimalId(String animalId);
}

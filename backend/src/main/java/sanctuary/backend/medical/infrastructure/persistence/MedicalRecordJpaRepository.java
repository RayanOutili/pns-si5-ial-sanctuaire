package sanctuary.backend.medical.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface MedicalRecordJpaRepository extends JpaRepository<MedicalRecordEntity, UUID> {

    Optional<MedicalRecordEntity> findByAnimalId(String animalId);

    boolean existsByAnimalId(String animalId);
}

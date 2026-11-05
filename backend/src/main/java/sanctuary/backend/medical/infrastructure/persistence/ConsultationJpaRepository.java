package sanctuary.backend.medical.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ConsultationJpaRepository extends JpaRepository<ConsultationEntity, UUID> {

    List<ConsultationEntity> findByAnimalId(String animalId);
}

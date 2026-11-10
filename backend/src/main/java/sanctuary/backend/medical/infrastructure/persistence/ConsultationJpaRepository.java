package sanctuary.backend.medical.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsultationJpaRepository extends JpaRepository<ConsultationEntity, UUID> {

    List<ConsultationEntity> findByAnimalIdOrderByConsultedAtDesc(String animalId);
}

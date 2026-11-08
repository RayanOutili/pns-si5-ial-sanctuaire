package sanctuary.backend.care.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ObservationJpaRepository extends JpaRepository<ObservationEntity, UUID> {

    List<ObservationEntity> findByAnimalIdOrderByRecordedAtDesc(String animalId);

    List<ObservationEntity> findAllByOrderByRecordedAtDesc();
}

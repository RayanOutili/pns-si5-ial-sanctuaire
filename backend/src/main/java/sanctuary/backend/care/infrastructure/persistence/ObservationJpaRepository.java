package sanctuary.backend.care.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface ObservationJpaRepository extends JpaRepository<ObservationEntity, UUID>,
        JpaSpecificationExecutor<ObservationEntity> {
}

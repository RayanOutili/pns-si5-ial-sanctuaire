package sanctuary.backend.care.infrastructure.persistence;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface MealJpaRepository extends JpaRepository<MealEntity, UUID>, JpaSpecificationExecutor<MealEntity> {
}

package sanctuary.backend.monitoring.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface BreachJpaRepository extends JpaRepository<BreachEntity, NormalRangeEntity.Key> {
}

package sanctuary.backend.monitoring.infrastructure.mqtt;

import org.springframework.data.jpa.repository.JpaRepository;

interface RejectedMessageRepository extends JpaRepository<RejectedMessageEntity, Long> {
}

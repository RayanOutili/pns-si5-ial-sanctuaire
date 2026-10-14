package sanctuary.backend.monitoring.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertStatus;

interface AlertJpaRepository extends JpaRepository<AlertEntity, UUID>, JpaSpecificationExecutor<AlertEntity> {

    Optional<AlertEntity> findBySubjectTypeAndSubjectIdAndQuantityAndKindAndStatusIn(
            String subjectType, String subjectId, String quantity, AlertKind kind, Collection<AlertStatus> statuses);
}

package sanctuary.backend.monitoring.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface NormalRangeJpaRepository extends JpaRepository<NormalRangeEntity, NormalRangeEntity.Key> {

    List<NormalRangeEntity> findByKeySubjectTypeAndKeySubjectId(String subjectType, String subjectId);
}

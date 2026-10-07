package sanctuary.backend.monitoring.infrastructure.persistence;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import sanctuary.backend.monitoring.domain.MonitoringProfile;
import sanctuary.backend.monitoring.domain.MonitoringProfileRepository;
import sanctuary.backend.monitoring.domain.NormalRange;
import sanctuary.backend.monitoring.domain.Subject;

/** reconstruit le profil d'un sujet à partir de ses plages normales en base */
@Repository
class JpaMonitoringProfileRepository implements MonitoringProfileRepository {

    private final NormalRangeJpaRepository jpa;

    JpaMonitoringProfileRepository(NormalRangeJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<MonitoringProfile> findBySubject(Subject subject) {
        List<NormalRangeEntity> rows = jpa.findByKeySubjectTypeAndKeySubjectId(subject.type(), subject.id());
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        Map<String, NormalRange> ranges = rows.stream()
                .collect(Collectors.toMap(NormalRangeEntity::quantity, NormalRangeEntity::toDomain));
        return Optional.of(new MonitoringProfile(subject, ranges));
    }
}

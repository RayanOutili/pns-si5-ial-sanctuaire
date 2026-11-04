package sanctuary.backend.monitoring.infrastructure.persistence;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import sanctuary.backend.monitoring.domain.SensorActivityRepository;

/** implémente avec JPA le port défini par le domaine */
@Repository
class JpaSensorActivityRepository implements SensorActivityRepository {

    private final SensorActivityJpaRepository jpa;

    JpaSensorActivityRepository(SensorActivityJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public void recordSeen(String deviceId, Instant at) {
        jpa.touch(deviceId, at);
    }

    @Override
    public Map<String, Instant> lastSeenBySensor() {
        return jpa.findAll().stream()
                .collect(Collectors.toMap(SensorActivityEntity::getDeviceId, SensorActivityEntity::getLastSeenAt));
    }
}

package sanctuary.backend.monitoring.infrastructure.persistence;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SensorActivityJpaRepository extends JpaRepository<SensorActivityEntity, String> {

    // un seul ordre pour créer ou mettre à jour et la date ne recule jamais
    @Modifying
    @Query(value = "INSERT INTO monitoring.sensor_activity (device_id, last_seen_at) VALUES (:deviceId, :at) "
            + "ON CONFLICT (device_id) DO UPDATE SET last_seen_at = "
            + "GREATEST(monitoring.sensor_activity.last_seen_at, EXCLUDED.last_seen_at)", nativeQuery = true)
    void touch(@Param("deviceId") String deviceId, @Param("at") Instant at);
}

package sanctuary.backend.monitoring.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** la dernière fois qu'on a reçu une mesure d'un capteur */
@Entity
@Table(schema = "monitoring", name = "sensor_activity")
class SensorActivityEntity {

    @Id
    @Column(name = "device_id")
    private String deviceId;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;

    protected SensorActivityEntity() {
        // requis par JPA
    }

    String getDeviceId() {
        return deviceId;
    }

    Instant getLastSeenAt() {
        return lastSeenAt;
    }
}

package sanctuary.backend.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

// Capteur installé, rattaché au sujet dont il mesure une grandeur
@Entity
@Table(schema = "registry", name = "sensor")
public class Sensor {

    // cinq minutes tant que personne n'a réglé la fréquence du capteur
    public static final int DEFAULT_EXPECTED_INTERVAL_SECONDS = 300;

    @Id
    @Column(name = "device_id")
    private String deviceId;

    private String quantity;

    @Column(name = "subject_type")
    private String subjectType;

    @Column(name = "subject_id")
    private String subjectId;

    // fréquence à laquelle le capteur envoie normalement une mesure
    @Column(name = "expected_interval_seconds")
    private int expectedIntervalSeconds;

    @Column(name = "installed_at")
    private Instant installedAt;

    protected Sensor() {
        // requis par JPA
    }

    public Sensor(String deviceId, String quantity, String subjectType, String subjectId) {
        this(deviceId, quantity, subjectType, subjectId, DEFAULT_EXPECTED_INTERVAL_SECONDS);
    }

    public Sensor(String deviceId, String quantity, String subjectType, String subjectId,
                  int expectedIntervalSeconds) {
        this.deviceId = deviceId;
        this.quantity = quantity;
        this.subjectType = subjectType;
        this.subjectId = subjectId;
        expectEvery(expectedIntervalSeconds);
        this.installedAt = Instant.now();
    }

    // la fréquence attendue change par exemple quand on règle le capteur autrement
    public void expectEvery(int seconds) {
        if (seconds <= 0) {
            throw new IllegalArgumentException("la fréquence attendue doit être d'au moins une seconde");
        }
        this.expectedIntervalSeconds = seconds;
    }

    // le capteur change de sujet ou de grandeur par exemple quand on le déplace
    public void attachTo(String quantity, String subjectType, String subjectId) {
        this.quantity = quantity;
        this.subjectType = subjectType;
        this.subjectId = subjectId;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getQuantity() {
        return quantity;
    }

    public String getSubjectType() {
        return subjectType;
    }

    public String getSubjectId() {
        return subjectId;
    }

    public int getExpectedIntervalSeconds() {
        return expectedIntervalSeconds;
    }

    public Instant getInstalledAt() {
        return installedAt;
    }
}

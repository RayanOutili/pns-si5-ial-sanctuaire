package sanctuary.backend.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Capteur installé, rattaché au sujet dont il mesure une grandeur
@Entity
@Table(schema = "registry", name = "sensor")
public class Sensor {

    @Id
    @Column(name = "device_id")
    private String deviceId;

    private String quantity;

    @Column(name = "subject_type")
    private String subjectType;

    @Column(name = "subject_id")
    private String subjectId;

    protected Sensor() {
        // requis par JPA
    }

    public Sensor(String deviceId, String quantity, String subjectType, String subjectId) {
        this.deviceId = deviceId;
        this.quantity = quantity;
        this.subjectType = subjectType;
        this.subjectId = subjectId;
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
}

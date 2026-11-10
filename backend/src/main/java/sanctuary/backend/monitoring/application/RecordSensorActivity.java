package sanctuary.backend.monitoring.application;

import java.time.Clock;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.SensorActivityRepository;

/** on retient quand un capteur a envoyé quelque chose pour pouvoir remarquer s'il se tait */
@Service
public class RecordSensorActivity {

    private final SensorActivityRepository activity;
    private final Clock clock;

    @Autowired
    public RecordSensorActivity(SensorActivityRepository activity) {
        this(activity, Clock.systemUTC());
    }

    public RecordSensorActivity(SensorActivityRepository activity, Clock clock) {
        this.activity = activity;
        this.clock = clock;
    }

    // la date retenue est celle de la réception car c'est elle qui dit si on reçoit encore quelque chose
    @Transactional
    public void handle(String deviceId) {
        activity.recordSeen(deviceId, clock.instant());
    }
}

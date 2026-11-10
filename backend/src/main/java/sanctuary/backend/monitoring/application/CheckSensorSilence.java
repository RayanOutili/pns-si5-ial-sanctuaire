package sanctuary.backend.monitoring.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.SensorActivityRepository;
import sanctuary.backend.monitoring.domain.SilenceDecision;
import sanctuary.backend.monitoring.domain.SilenceEvaluator;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.registry.application.RegistryDirectory;
import sanctuary.backend.registry.application.SensorInfo;

/**
 * ouvre une alerte pour chaque capteur qui n'a rien envoyé depuis plus de trois fois sa fréquence attendue
 * et la ferme quand il reparle
 * un capteur qui n'a jamais rien envoyé est jugé depuis son installation
 */
@Service
public class CheckSensorSilence {

    private static final Logger log = LoggerFactory.getLogger(CheckSensorSilence.class);

    private final RegistryDirectory registry;
    private final SensorActivityRepository activity;
    private final AlertRepository alerts;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final int factor;
    private final SilenceEvaluator evaluator;
    // on ne juge pas le silence d'avant cette date par exemple celui d'un backend arrêté ou d'une télémétrie tombée
    private Instant observingSince;

    @Autowired
    public CheckSensorSilence(RegistryDirectory registry, SensorActivityRepository activity,
                              AlertRepository alerts, ApplicationEventPublisher events,
                              @Value("${monitoring.silence.sensor-factor:3}") int factor) {
        this(registry, activity, alerts, events, Clock.systemUTC(), factor);
    }

    public CheckSensorSilence(RegistryDirectory registry, SensorActivityRepository activity,
                              AlertRepository alerts, ApplicationEventPublisher events, Clock clock, int factor) {
        this.registry = registry;
        this.activity = activity;
        this.alerts = alerts;
        this.events = events;
        this.clock = clock;
        this.factor = factor;
        this.evaluator = new SilenceEvaluator(clock);
        this.observingSince = clock.instant();
    }

    @Transactional
    public void run() {
        // si la télémétrie est muette tous les capteurs le paraissent et la cause est déjà signalée
        if (alerts.findActive(Subject.TELEMETRY, Alert.TELEMETRY_QUANTITY, AlertKind.TELEMETRY_SILENT).isPresent()) {
            observingSince = clock.instant();
            return;
        }

        List<SensorInfo> sensors = registry.sensors();
        Map<String, Instant> lastSeen = activity.lastSeenBySensor();
        for (SensorInfo sensor : sensors) {
            check(sensor, lastSeen.get(sensor.deviceId()));
        }
        resolveForRemovedSensors(sensors);
    }

    private void check(SensorInfo sensor, Instant lastSeen) {
        Instant lastSign = latest(latest(sensor.installedAt(), lastSeen), observingSince);
        Subject subject = Subject.sensor(sensor.deviceId());
        Optional<Alert> active = alerts.findActive(subject, sensor.quantity(), AlertKind.SENSOR_SILENT);
        switch (evaluator.decide(lastSign, sensor.expectedInterval().multipliedBy(factor), active.isPresent())) {
            case SilenceDecision.RaiseAlert(Duration silentFor) -> {
                Alert alert = Alert.sensorSilent(sensor.deviceId(), sensor.quantity(), silentFor,
                        sensor.expectedInterval(), clock.instant());
                alerts.save(alert);
                events.publishEvent(AlertRaised.of(alert));
            }
            case SilenceDecision.ResolveAlert resolve -> {
                Alert alert = active.orElseThrow();
                alert.resolve(clock.instant());
                alerts.save(alert);
                log.info("Alerte {} résolue : le capteur {} reparle", alert.id(), sensor.deviceId());
            }
            case SilenceDecision.NothingToDo nothing -> {
                // le capteur parle normalement ou l'alerte est déjà ouverte
            }
        }
    }

    // un capteur retiré du Registre ne parlera plus jamais donc son alerte n'a plus de raison de rester
    private void resolveForRemovedSensors(List<SensorInfo> sensors) {
        Set<String> installed = sensors.stream().map(SensorInfo::deviceId).collect(Collectors.toSet());
        Set<AlertStatus> active = Set.of(AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED);
        for (Alert alert : alerts.findMatching(Set.of(), active)) {
            if (alert.kind() == AlertKind.SENSOR_SILENT && !installed.contains(alert.subject().id())) {
                alert.resolve(clock.instant());
                alerts.save(alert);
                log.info("Alerte {} résolue : le capteur {} a été retiré", alert.id(), alert.subject().id());
            }
        }
    }

    private static Instant latest(Instant a, Instant b) {
        if (a == null) {
            return b;
        }
        return b != null && b.isAfter(a) ? b : a;
    }
}

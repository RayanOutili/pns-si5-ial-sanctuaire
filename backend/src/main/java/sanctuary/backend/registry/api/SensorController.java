package sanctuary.backend.registry.api;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.registry.domain.Sensor;
import sanctuary.backend.registry.domain.SensorChanged;
import sanctuary.backend.registry.infrastructure.AnimalRepository;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;
import sanctuary.backend.registry.infrastructure.SensorRepository;

/**
 * les capteurs installés et le sujet que chacun mesure
 * pas d'authentification pour l'instant on l'ajoutera avec le module dédié
 */
@RestController
@RequestMapping("/api/registre/capteurs")
class SensorController {

    private static final Set<String> SUBJECT_TYPES = Set.of("enclosure", "animal");

    private final SensorRepository sensors;
    private final EnclosureRepository enclosures;
    private final AnimalRepository animals;
    private final ApplicationEventPublisher events;

    SensorController(SensorRepository sensors, EnclosureRepository enclosures, AnimalRepository animals,
                     ApplicationEventPublisher events) {
        this.sensors = sensors;
        this.enclosures = enclosures;
        this.animals = animals;
        this.events = events;
    }

    @GetMapping
    List<SensorView> list() {
        return sensors.findAll().stream().map(SensorView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    SensorView install(@RequestBody NewSensor request) {
        if (sensors.existsById(request.deviceId())) {
            throw new IllegalStateException("le capteur " + request.deviceId() + " est déjà installé");
        }
        checkSubject(request.quantity(), request.subject());
        Sensor sensor = sensors.save(new Sensor(request.deviceId(), request.quantity(),
                request.subject().type(), request.subject().id(),
                request.expectedIntervalSeconds() == null ? Sensor.DEFAULT_EXPECTED_INTERVAL_SECONDS
                        : request.expectedIntervalSeconds()));
        events.publishEvent(new SensorChanged(sensor.getDeviceId()));
        return SensorView.of(sensor);
    }

    @PutMapping("/{deviceId}")
    @Transactional
    SensorView move(@PathVariable String deviceId, @RequestBody SensorTarget request) {
        Sensor sensor = sensors.findById(deviceId)
                .orElseThrow(() -> new NoSuchElementException("capteur inconnu " + deviceId));
        checkSubject(request.quantity(), request.subject());
        sensor.attachTo(request.quantity(), request.subject().type(), request.subject().id());
        // sans fréquence dans la requête on garde celle déjà réglée
        if (request.expectedIntervalSeconds() != null) {
            sensor.expectEvery(request.expectedIntervalSeconds());
        }
        events.publishEvent(new SensorChanged(deviceId));
        return SensorView.of(sensors.save(sensor));
    }

    @DeleteMapping("/{deviceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void remove(@PathVariable String deviceId) {
        Sensor sensor = sensors.findById(deviceId)
                .orElseThrow(() -> new NoSuchElementException("capteur inconnu " + deviceId));
        sensors.delete(sensor);
        events.publishEvent(new SensorChanged(deviceId));
    }

    // le sujet mesuré doit exister dans le Registre
    private void checkSubject(String quantity, SubjectView subject) {
        if (quantity == null || quantity.isBlank() || subject == null || !SUBJECT_TYPES.contains(subject.type())) {
            throw new IllegalArgumentException("il faut une grandeur et un sujet de type enclosure ou animal");
        }
        boolean exists = subject.type().equals("enclosure")
                ? enclosures.existsById(subject.id())
                : animals.existsById(subject.id());
        if (!exists) {
            throw new NoSuchElementException(subject.type() + " inconnu " + subject.id());
        }
    }

    record SubjectView(String type, String id) {
    }

    record NewSensor(String deviceId, String quantity, SubjectView subject, Integer expectedIntervalSeconds) {
    }

    record SensorTarget(String quantity, SubjectView subject, Integer expectedIntervalSeconds) {
    }

    record SensorView(String deviceId, String quantity, SubjectView subject, int expectedIntervalSeconds,
                      Instant installedAt) {
        static SensorView of(Sensor sensor) {
            return new SensorView(sensor.getDeviceId(), sensor.getQuantity(),
                    new SubjectView(sensor.getSubjectType(), sensor.getSubjectId()),
                    sensor.getExpectedIntervalSeconds(), sensor.getInstalledAt());
        }
    }
}

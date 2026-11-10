package sanctuary.backend.registry.application;

import java.time.Duration;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.registry.domain.AnimalAssignment;
import sanctuary.backend.registry.domain.Sensor;
import sanctuary.backend.registry.infrastructure.AnimalAssignmentRepository;
import sanctuary.backend.registry.infrastructure.AnimalRepository;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;
import sanctuary.backend.registry.infrastructure.SensorRepository;

/**
 * ce que le Registre répond aux autres modules sans qu'ils lisent ses tables
 * c'est la seule porte d'entrée du Registre pour le reste du backend
 */
@Service
public class RegistryDirectory {

    private final EnclosureRepository enclosures;
    private final AnimalRepository animals;
    private final AnimalAssignmentRepository assignments;
    private final SensorRepository sensors;

    public RegistryDirectory(EnclosureRepository enclosures, AnimalRepository animals,
                             AnimalAssignmentRepository assignments, SensorRepository sensors) {
        this.enclosures = enclosures;
        this.animals = animals;
        this.assignments = assignments;
        this.sensors = sensors;
    }

    // un sujet est un enclos ou un animal connu du Registre
    @Transactional(readOnly = true)
    public boolean subjectExists(String type, String id) {
        return switch (type) {
            case "enclosure" -> enclosures.existsById(id);
            case "animal" -> animals.existsById(id);
            default -> false;
        };
    }

    // les animaux qui vivent dans l'enclos aujourd'hui
    @Transactional(readOnly = true)
    public List<String> animalsIn(String enclosureId) {
        return assignments.findByEnclosureIdAndEndDateIsNull(enclosureId).stream()
                .map(AnimalAssignment::getAnimalId).toList();
    }

    // tous les capteurs installés avec leur fréquence attendue
    @Transactional(readOnly = true)
    public List<SensorInfo> sensors() {
        return sensors.findAll().stream()
                .map(sensor -> new SensorInfo(sensor.getDeviceId(), sensor.getQuantity(), sensor.getSubjectType(),
                        sensor.getSubjectId(), Duration.ofSeconds(sensor.getExpectedIntervalSeconds()),
                        sensor.getInstalledAt()))
                .toList();
    }

    // les capteurs qui mesurent ce sujet aujourd'hui
    @Transactional(readOnly = true)
    public List<String> sensorsOn(String subjectType, String subjectId) {
        return sensors.findBySubjectTypeAndSubjectId(subjectType, subjectId).stream()
                .map(Sensor::getDeviceId).toList();
    }
}

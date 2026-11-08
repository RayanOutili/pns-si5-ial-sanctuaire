package sanctuary.backend.care.application;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.registry.application.RegistryDirectory;

/** Consultation des observations enregistrées */
@Service
public class ListObservations {

    private final ObservationRepository observations;
    private final RegistryDirectory registry;

    public ListObservations(ObservationRepository observations, RegistryDirectory registry) {
        this.observations = observations;
        this.registry = registry;
    }

    @Transactional(readOnly = true)
    public List<Observation> list(String enclosureId, String animalId) {
        if (animalId != null && !animalId.isBlank()) {
            return observations.findByAnimalId(animalId);
        }
        if (enclosureId != null && !enclosureId.isBlank()) {
            List<String> animalIds = registry.animalsIn(enclosureId);
            return animalIds.stream()
                    .flatMap(id -> observations.findByAnimalId(id).stream())
                    .sorted(Comparator.comparing(Observation::recordedAt).reversed())
                    .toList();
        }
        return observations.findAll();
    }

    @Transactional(readOnly = true)
    public List<Observation> list(String animalId) {
        return list(null, animalId);
    }

    @Transactional(readOnly = true)
    public Observation get(UUID id) {
        return observations.findById(id)
                .orElseThrow(() -> new NoSuchElementException("observation inconnue : " + id));
    }
}

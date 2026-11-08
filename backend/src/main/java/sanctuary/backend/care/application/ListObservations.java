package sanctuary.backend.care.application;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationRepository;

/** Consultation des observations enregistrées */
@Service
public class ListObservations {

    private final ObservationRepository observations;

    public ListObservations(ObservationRepository observations) {
        this.observations = observations;
    }

    @Transactional(readOnly = true)
    public List<Observation> list(String animalId) {
        if (animalId == null || animalId.isBlank()) {
            return observations.findAll();
        }
        return observations.findByAnimalId(animalId);
    }

    @Transactional(readOnly = true)
    public Observation get(UUID id) {
        return observations.findById(id)
                .orElseThrow(() -> new NoSuchElementException("observation inconnue : " + id));
    }
}

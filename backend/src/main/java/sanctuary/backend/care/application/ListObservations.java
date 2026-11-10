package sanctuary.backend.care.application;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.care.domain.Period;

/** les observations d'un animal ou de tous ceux d'un enclos sur une période */
@Service
public class ListObservations {

    private final ObservationRepository observations;
    private final CareAnimals animals;

    public ListObservations(ObservationRepository observations, CareAnimals animals) {
        this.observations = observations;
        this.animals = animals;
    }

    @Transactional(readOnly = true)
    public List<Observation> list(String animalId, String enclosureId, Instant from, Instant to) {
        Period period = new Period(from, to);
        Set<String> animalIds = animals.animalsOf(animalId, enclosureId);
        if (animalIds.isEmpty()) {
            return List.of();
        }
        return observations.findByAnimals(animalIds, period);
    }
}

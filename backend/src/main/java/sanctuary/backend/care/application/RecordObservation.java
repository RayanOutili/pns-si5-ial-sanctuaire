package sanctuary.backend.care.application;

import java.time.Instant;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationFlagged;
import sanctuary.backend.care.domain.ObservationRepository;

/**
 * le soigneur note une observation et peut la signaler au vétérinaire dans le même geste
 * l'auteur viendra du jeton de connexion quand l'authentification sera en place
 */
@Service
public class RecordObservation {

    private final ObservationRepository observations;
    private final CareAnimals animals;
    private final ApplicationEventPublisher events;

    public RecordObservation(ObservationRepository observations, CareAnimals animals,
                             ApplicationEventPublisher events) {
        this.observations = observations;
        this.animals = animals;
        this.events = events;
    }

    // sans date on prend l'instant présent
    @Transactional
    public Observation handle(String animalId, String author, String text, Instant observedAt, boolean flagged) {
        animals.requireAnimal(animalId);
        Instant now = Instant.now();
        Observation observation = Observation.write(animalId, author, text, observedAt == null ? now : observedAt, now);
        ObservationFlagged event = flagged ? observation.flag(author, now) : null;
        observations.save(observation);
        if (event != null) {
            // les écouteurs ne le reçoivent qu'une fois la transaction validée
            events.publishEvent(event);
        }
        return observation;
    }
}

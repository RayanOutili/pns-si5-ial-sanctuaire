package sanctuary.backend.care.application;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationFlagged;
import sanctuary.backend.care.domain.ObservationRepository;

/** le soigneur signale après coup une observation déjà notée */
@Service
public class FlagObservation {

    private final ObservationRepository observations;
    private final ApplicationEventPublisher events;

    public FlagObservation(ObservationRepository observations, ApplicationEventPublisher events) {
        this.observations = observations;
        this.events = events;
    }

    @Transactional
    public Observation handle(UUID observationId, String by) {
        Observation observation = observations.findById(observationId)
                .orElseThrow(() -> new NoSuchElementException("observation inconnue " + observationId));
        ObservationFlagged event = observation.flag(by, Instant.now());
        observations.save(observation);
        events.publishEvent(event);
        return observation;
    }
}

package sanctuary.backend.care.application;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationReported;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.care.domain.ObservationType;

/** Cas d'usage : saisie d'une observation ou d'un repas par un soigneur */
@Service
public class RecordObservation {

    private final ObservationRepository observations;
    private final ApplicationEventPublisher events;

    public RecordObservation(ObservationRepository observations, ApplicationEventPublisher events) {
        this.observations = observations;
        this.events = events;
    }

    @Transactional
    public Observation handle(String animalId, String keeperId, ObservationType type,
                              String content, boolean flagged) {
        Observation observation = Observation.record(animalId, keeperId, type, content, flagged);
        Observation saved = observations.save(observation);

        events.publishEvent(new ObservationReported(
                saved.id(),
                saved.animalId(),
                saved.keeperId(),
                saved.type(),
                saved.content(),
                saved.isFlagged(),
                saved.recordedAt()
        ));

        return saved;
    }
}

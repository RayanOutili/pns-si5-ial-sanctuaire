package sanctuary.backend.care.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationReported;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.care.domain.ObservationType;

class RecordObservationTest {

    private final ObservationRepository repository = mock(ObservationRepository.class);
    private final ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
    private final RecordObservation recordObservation = new RecordObservation(repository, eventPublisher);

    @Test
    void savesObservationAndPublishesEvent() {
        when(repository.save(any(Observation.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Observation saved = recordObservation.handle(
                "nayla",
                "camille",
                ObservationType.OBSERVATION,
                "Nayla a une petite égratignure",
                true
        );

        assertThat(saved.animalId()).isEqualTo("nayla");
        assertThat(saved.isFlagged()).isTrue();
        verify(repository).save(any(Observation.class));

        ArgumentCaptor<ObservationReported> eventCaptor = ArgumentCaptor.forClass(ObservationReported.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());

        ObservationReported event = eventCaptor.getValue();
        assertThat(event.animalId()).isEqualTo("nayla");
        assertThat(event.keeperId()).isEqualTo("camille");
        assertThat(event.content()).isEqualTo("Nayla a une petite égratignure");
        assertThat(event.flagged()).isTrue();
    }
}

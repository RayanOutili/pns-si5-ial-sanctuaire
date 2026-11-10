package sanctuary.backend.care.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationFlagged;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.registry.application.RegistryDirectory;

/** noter une observation vérifie l'animal et n'annonce l'événement que si elle est signalée */
class RecordObservationTest {

    private final ObservationRepository observations = mock(ObservationRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final RecordObservation recordObservation =
            new RecordObservation(observations, new CareAnimals(registry), events);

    @Test
    void savesAnObservationWithoutTellingTheVeterinary() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        Observation observation = recordObservation.handle("nayla", "camille", "Nayla a bien mangé", null, false);

        verify(observations).save(observation);
        verifyNoInteractions(events);
        assertThat(observation.isFlagged()).isFalse();
        assertThat(observation.observedAt()).isBetween(Instant.now().minusSeconds(5), Instant.now().plusSeconds(1));
    }

    @Test
    void publishesTheEventWhenTheObservationIsFlagged() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        Observation observation = recordObservation.handle("nayla", "camille", "Nayla boite et a peu mangé",
                Instant.parse("2026-10-18T08:00:00Z"), true);

        verify(observations).save(observation);
        ArgumentCaptor<Object> published = ArgumentCaptor.forClass(Object.class);
        verify(events).publishEvent(published.capture());
        ObservationFlagged event = (ObservationFlagged) published.getValue();
        assertThat(event.observationId()).isEqualTo(observation.id());
        assertThat(event.animalId()).isEqualTo("nayla");
        assertThat(event.text()).isEqualTo("Nayla boite et a peu mangé");
        assertThat(event.flaggedBy()).isEqualTo("camille");
    }

    @Test
    void refusesAnUnknownAnimal() {
        when(registry.subjectExists("animal", "fantome")).thenReturn(false);

        assertThatThrownBy(() -> recordObservation.handle("fantome", "camille", "boite", null, true))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("animal inconnu fantome");
        verify(observations, never()).save(any());
        verifyNoInteractions(events);
    }

    @Test
    void publishesNothingWhenTheObservationIsInvalid() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        assertThatThrownBy(() -> recordObservation.handle("nayla", "camille", " ", null, true))
                .isInstanceOf(IllegalArgumentException.class);
        verify(observations, never()).save(any());
        verifyNoInteractions(events);
    }
}

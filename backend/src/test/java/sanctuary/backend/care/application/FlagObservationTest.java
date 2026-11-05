package sanctuary.backend.care.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationFlagged;
import sanctuary.backend.care.domain.ObservationRepository;

/** signaler après coup une observation déjà notée */
class FlagObservationTest {

    private final ObservationRepository observations = mock(ObservationRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final FlagObservation flagObservation = new FlagObservation(observations, events);
    private final Observation observation = Observation.write("nayla", "camille", "Nayla boite", Instant.now().minusSeconds(60), Instant.now());

    @Test
    void flagsAndPublishesTheEvent() {
        when(observations.findById(observation.id())).thenReturn(Optional.of(observation));

        flagObservation.handle(observation.id(), "alex");

        assertThat(observation.isFlagged()).isTrue();
        assertThat(observation.flaggedBy()).isEqualTo("alex");
        verify(observations).save(observation);
        verify(events).publishEvent(any(ObservationFlagged.class));
    }

    @Test
    void refusesToFlagTwice() {
        when(observations.findById(observation.id())).thenReturn(Optional.of(observation));
        flagObservation.handle(observation.id(), "alex");

        assertThatThrownBy(() -> flagObservation.handle(observation.id(), "alex"))
                .isInstanceOf(IllegalStateException.class);
        verify(events).publishEvent(any(ObservationFlagged.class));
    }

    @Test
    void refusesAnUnknownObservation() {
        UUID unknown = UUID.randomUUID();
        when(observations.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> flagObservation.handle(unknown, "alex"))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("observation inconnue");
        verify(observations, never()).save(any());
    }
}

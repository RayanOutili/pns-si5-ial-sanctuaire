package sanctuary.backend.care.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.junit.jupiter.api.Test;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.care.domain.Period;
import sanctuary.backend.registry.application.RegistryDirectory;

/** les observations d'un enclos sont celles des animaux que le Registre y place aujourd'hui */
class ListObservationsTest {

    private final ObservationRepository observations = mock(ObservationRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final ListObservations listObservations = new ListObservations(observations, new CareAnimals(registry));
    private final Instant from = Instant.parse("2026-10-18T00:00:00Z");
    private final Instant to = Instant.parse("2026-10-18T23:59:59Z");

    @Test
    void listsOneAnimalOnAPeriod() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        listObservations.list("nayla", null, from, to);

        verify(observations).findByAnimals(Set.of("nayla"), new Period(from, to));
    }

    @Test
    void asksTheRegistryWhoLivesInTheEnclosure() {
        when(registry.subjectExists("enclosure", "bassin-loutres")).thenReturn(true);
        when(registry.animalsIn("bassin-loutres")).thenReturn(List.of("nayla", "oscar"));

        listObservations.list(null, "bassin-loutres", null, null);

        verify(observations).findByAnimals(Set.of("nayla", "oscar"), Period.ALL);
    }

    @Test
    void anEmptyEnclosureHasNoObservationAndCostsNoQuery() {
        when(registry.subjectExists("enclosure", "vide")).thenReturn(true);
        when(registry.animalsIn("vide")).thenReturn(List.of());

        assertThat(listObservations.list(null, "vide", null, null)).isEmpty();
        verifyNoInteractions(observations);
    }

    @Test
    void refusesAnUnknownAnimalOrEnclosure() {
        assertThatThrownBy(() -> listObservations.list("fantome", null, null, null))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("animal inconnu");
        assertThatThrownBy(() -> listObservations.list(null, "fantome", null, null))
                .isInstanceOf(NoSuchElementException.class).hasMessageContaining("enclos inconnu");
    }

    @Test
    void needsExactlyOneOfAnimalOrEnclosure() {
        assertThatThrownBy(() -> listObservations.list(null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("un animal ou un enclos");
        assertThatThrownBy(() -> listObservations.list("nayla", "bassin-loutres", null, null))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("pas les deux");
    }

    @Test
    void refusesAnInvertedPeriod() {
        assertThatThrownBy(() -> listObservations.list("nayla", null, to, from))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("à l'envers");
    }
}

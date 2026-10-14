package sanctuary.backend.registry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sanctuary.backend.registry.domain.Animal;
import sanctuary.backend.registry.domain.AnimalAssignment;
import sanctuary.backend.registry.domain.Enclosure;
import sanctuary.backend.registry.infrastructure.AnimalAssignmentRepository;
import sanctuary.backend.registry.infrastructure.AnimalRepository;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;

/** le transfert d'un animal avec des dépôts simulés et sans Spring */
class TransferAnimalTest {

    private final LocalDate arrival = LocalDate.parse("2026-09-15");
    private final AnimalRepository animals = mock(AnimalRepository.class);
    private final EnclosureRepository enclosures = mock(EnclosureRepository.class);
    private final AnimalAssignmentRepository assignments = mock(AnimalAssignmentRepository.class);
    private final TransferAnimal transfer = new TransferAnimal(animals, enclosures, assignments);
    private AnimalAssignment inPool;

    @BeforeEach
    void setUp() {
        when(animals.findById("nayla")).thenReturn(Optional.of(
                new Animal("nayla", "Nayla", "Loutre d'Europe", Animal.Sex.FEMALE, null, arrival)));
        when(enclosures.findById("infirmerie")).thenReturn(Optional.of(
                new Enclosure("infirmerie", "Infirmerie", "terrestrial", 1)));
        when(enclosures.findById("bassin-loutres")).thenReturn(Optional.of(
                new Enclosure("bassin-loutres", "Bassin des loutres", "aquatic", 6)));
        inPool = new AnimalAssignment("nayla", "bassin-loutres", arrival);
        when(assignments.findByAnimalIdAndEndDateIsNull("nayla")).thenReturn(Optional.of(inPool));
        when(assignments.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void closesCurrentAssignmentAndOpensANewOne() {
        AnimalAssignment moved = transfer.handle("nayla", "infirmerie", arrival.plusDays(20));

        assertThat(inPool.getEndDate()).isEqualTo(arrival.plusDays(20));
        assertThat(moved.getEnclosureId()).isEqualTo("infirmerie");
        assertThat(moved.isCurrent()).isTrue();
    }

    @Test
    void refusesAFullEnclosure() {
        when(assignments.countByEnclosureIdAndEndDateIsNull("infirmerie")).thenReturn(1L);

        assertThatThrownBy(() -> transfer.handle("nayla", "infirmerie", arrival.plusDays(20)))
                .hasMessageContaining("plein");
        assertThat(inPool.isCurrent()).isTrue();
        verify(assignments, never()).save(any());
    }

    @Test
    void refusesADateBeforeArrival() {
        assertThatThrownBy(() -> transfer.handle("nayla", "infirmerie", arrival.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refusesTheEnclosureItIsAlreadyIn() {
        assertThatThrownBy(() -> transfer.handle("nayla", "bassin-loutres", arrival.plusDays(1)))
                .hasMessageContaining("déjà");
    }
}

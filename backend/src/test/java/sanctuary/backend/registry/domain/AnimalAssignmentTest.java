package sanctuary.backend.registry.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** une affectation se ferme une seule fois et jamais avant son début */
class AnimalAssignmentTest {

    private final LocalDate start = LocalDate.parse("2026-09-15");

    @Test
    void endsAndStaysInHistory() {
        AnimalAssignment assignment = new AnimalAssignment("nayla", "bassin-loutres", start);

        assignment.endOn(start.plusDays(10));

        assertThat(assignment.isCurrent()).isFalse();
        assertThat(assignment.getEndDate()).isEqualTo(start.plusDays(10));
    }

    @Test
    void cannotEndBeforeItStarts() {
        AnimalAssignment assignment = new AnimalAssignment("nayla", "bassin-loutres", start);

        assertThatThrownBy(() -> assignment.endOn(start.minusDays(1))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cannotEndTwice() {
        AnimalAssignment assignment = new AnimalAssignment("nayla", "bassin-loutres", start);
        assignment.endOn(start);

        assertThatThrownBy(() -> assignment.endOn(start)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void enclosureRefusesAnimalWhenFull() {
        Enclosure pool = new Enclosure("bassin-loutres", "Bassin des loutres", "aquatic", 2);

        pool.checkRoomFor(1);
        assertThatThrownBy(() -> pool.checkRoomFor(2)).hasMessageContaining("plein");
    }
}

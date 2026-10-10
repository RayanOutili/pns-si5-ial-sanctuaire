package sanctuary.backend.registry.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** les règles d'une fiche animal */
class AnimalTest {

    private final LocalDate arrival = LocalDate.parse("2026-09-15");

    @Test
    void acceptsUnknownBirthDate() {
        Animal oscar = new Animal("oscar", "Oscar", "Loutre d'Europe", Animal.Sex.MALE, null, arrival);

        assertThat(oscar.getBirthDate()).isNull();
    }

    @Test
    void refusesArrivalBeforeBirth() {
        assertThatThrownBy(() -> new Animal("nayla", "Nayla", "Loutre d'Europe", Animal.Sex.FEMALE,
                arrival.plusDays(1), arrival)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void requiresAName() {
        assertThatThrownBy(() -> new Animal("x", " ", "Loutre d'Europe", Animal.Sex.UNKNOWN, null, arrival))
                .hasMessageContaining("name");
    }
}

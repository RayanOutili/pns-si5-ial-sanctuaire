package sanctuary.backend.care.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** un repas dit ce qui a été servi et ce que l'animal en a mangé */
class MealTest {

    private final Instant now = Instant.parse("2026-10-18T10:00:00Z");

    @Test
    void remembersWhatWasServedAndEaten() {
        Meal meal = Meal.serve("nayla", "camille", now.minusSeconds(600), "poisson", 450, Eaten.PARTLY, now);

        assertThat(meal.food()).isEqualTo("poisson");
        assertThat(meal.quantityGrams()).isEqualTo(450);
        assertThat(meal.eaten()).isEqualTo(Eaten.PARTLY);
    }

    @Test
    void needsAPositiveQuantity() {
        assertThatThrownBy(() -> Meal.serve("nayla", "camille", now, "poisson", 0, Eaten.ALL, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("grammes");
        assertThatThrownBy(() -> Meal.serve("nayla", "camille", now, "poisson", -5, Eaten.ALL, now))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Meal.serve("nayla", "camille", now, "poisson", Double.NaN, Eaten.ALL, now))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void needsFoodAnAuthorAndWhatWasEaten() {
        assertThatThrownBy(() -> Meal.serve("nayla", "camille", now, " ", 100, Eaten.ALL, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("aliment");
        assertThatThrownBy(() -> Meal.serve("nayla", "", now, "poisson", 100, Eaten.ALL, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("qui a donné");
        assertThatThrownBy(() -> Meal.serve("nayla", "camille", now, "poisson", 100, null, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("mangé");
    }

    @Test
    void cannotBeDatedInTheFuture() {
        assertThatThrownBy(() -> Meal.serve("nayla", "camille", now.plusSeconds(1), "poisson", 100, Eaten.ALL, now))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("futur");
    }
}

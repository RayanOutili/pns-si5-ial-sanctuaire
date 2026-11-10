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
import org.junit.jupiter.api.Test;
import sanctuary.backend.care.domain.Eaten;
import sanctuary.backend.care.domain.Meal;
import sanctuary.backend.care.domain.MealRepository;
import sanctuary.backend.registry.application.RegistryDirectory;

/** noter un repas vérifie l'animal puis l'enregistre */
class RecordMealTest {

    private final MealRepository meals = mock(MealRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final RecordMeal recordMeal = new RecordMeal(meals, new CareAnimals(registry));

    @Test
    void savesTheMeal() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        Meal meal = recordMeal.handle("nayla", "camille", null, "poisson", 450, Eaten.PARTLY);

        verify(meals).save(meal);
        assertThat(meal.mealAt()).isBetween(Instant.now().minusSeconds(5), Instant.now().plusSeconds(1));
    }

    @Test
    void refusesAnUnknownAnimal() {
        assertThatThrownBy(() -> recordMeal.handle("fantome", "camille", null, "poisson", 450, Eaten.ALL))
                .isInstanceOf(NoSuchElementException.class);
        verify(meals, never()).save(any());
    }

    @Test
    void refusesAnInvalidMeal() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        assertThatThrownBy(() -> recordMeal.handle("nayla", "camille", null, "poisson", 0, Eaten.ALL))
                .isInstanceOf(IllegalArgumentException.class);
        verify(meals, never()).save(any());
    }
}

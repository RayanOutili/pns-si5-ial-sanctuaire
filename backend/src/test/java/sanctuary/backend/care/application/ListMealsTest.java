package sanctuary.backend.care.application;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import sanctuary.backend.care.domain.MealRepository;
import sanctuary.backend.care.domain.Period;
import sanctuary.backend.registry.application.RegistryDirectory;

/** les repas d'un enclos sont ceux des animaux que le Registre y place aujourd'hui */
class ListMealsTest {

    private final MealRepository meals = mock(MealRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final ListMeals listMeals = new ListMeals(meals, new CareAnimals(registry));

    @Test
    void listsOneAnimalOnAPeriod() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        Instant from = Instant.parse("2026-10-18T00:00:00Z");

        listMeals.list("nayla", null, from, null);

        verify(meals).findByAnimals(Set.of("nayla"), new Period(from, null));
    }

    @Test
    void listsTheAnimalsOfAnEnclosure() {
        when(registry.subjectExists("enclosure", "bassin-loutres")).thenReturn(true);
        when(registry.animalsIn("bassin-loutres")).thenReturn(List.of("nayla", "oscar"));

        listMeals.list(null, "bassin-loutres", null, null);

        verify(meals).findByAnimals(Set.of("nayla", "oscar"), Period.ALL);
    }
}

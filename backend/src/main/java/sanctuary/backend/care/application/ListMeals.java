package sanctuary.backend.care.application;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Meal;
import sanctuary.backend.care.domain.MealRepository;
import sanctuary.backend.care.domain.Period;

/** les repas d'un animal ou de tous ceux d'un enclos sur une période */
@Service
public class ListMeals {

    private final MealRepository meals;
    private final CareAnimals animals;

    public ListMeals(MealRepository meals, CareAnimals animals) {
        this.meals = meals;
        this.animals = animals;
    }

    @Transactional(readOnly = true)
    public List<Meal> list(String animalId, String enclosureId, Instant from, Instant to) {
        Period period = new Period(from, to);
        Set<String> animalIds = animals.animalsOf(animalId, enclosureId);
        if (animalIds.isEmpty()) {
            return List.of();
        }
        return meals.findByAnimals(animalIds, period);
    }
}

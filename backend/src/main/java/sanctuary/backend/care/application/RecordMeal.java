package sanctuary.backend.care.application;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Eaten;
import sanctuary.backend.care.domain.Meal;
import sanctuary.backend.care.domain.MealRepository;
import sanctuary.backend.registry.application.RegistryDirectory;

@Service
public class RecordMeal {

    private final MealRepository meals;

    public RecordMeal(MealRepository meals) {
        this.meals = meals;
    }

    @Transactional
    public Meal handle(String animalId, String keeperId, String food, int quantityGrams, Eaten eaten, Instant mealAt) {
        Meal meal = Meal.record(animalId, keeperId, food, quantityGrams, eaten, mealAt);
        return meals.save(meal);
    }
}

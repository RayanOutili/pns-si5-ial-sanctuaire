package sanctuary.backend.care.application;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Eaten;
import sanctuary.backend.care.domain.Meal;
import sanctuary.backend.care.domain.MealRepository;

/**
 * le soigneur note un repas donné à un animal
 * l'auteur viendra du jeton de connexion quand l'authentification sera en place
 */
@Service
public class RecordMeal {

    private final MealRepository meals;
    private final CareAnimals animals;

    public RecordMeal(MealRepository meals, CareAnimals animals) {
        this.meals = meals;
        this.animals = animals;
    }

    // sans date on prend l'instant présent
    @Transactional
    public Meal handle(String animalId, String author, Instant mealAt, String food, double quantityGrams,
                       Eaten eaten) {
        animals.requireAnimal(animalId);
        Instant now = Instant.now();
        Meal meal = Meal.serve(animalId, author, mealAt == null ? now : mealAt, food, quantityGrams, eaten, now);
        meals.save(meal);
        return meal;
    }
}

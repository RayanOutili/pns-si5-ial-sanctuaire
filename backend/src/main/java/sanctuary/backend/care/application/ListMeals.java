package sanctuary.backend.care.application;

import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.care.domain.Meal;
import sanctuary.backend.care.domain.MealRepository;
import sanctuary.backend.registry.application.RegistryDirectory;

@Service
public class ListMeals {

    private final MealRepository meals;
    private final RegistryDirectory registry;

    public ListMeals(MealRepository meals, RegistryDirectory registry) {
        this.meals = meals;
        this.registry = registry;
    }

    @Transactional(readOnly = true)
    public List<Meal> list(String enclosureId, String animalId) {
        if (animalId != null && !animalId.isBlank()) {
            return meals.findByAnimalId(animalId);
        }
        if (enclosureId != null && !enclosureId.isBlank()) {
            List<String> animalIds = registry.animalsIn(enclosureId);
            return animalIds.stream()
                    .flatMap(id -> meals.findByAnimalId(id).stream())
                    .sorted(Comparator.comparing(Meal::mealAt).reversed())
                    .toList();
        }
        return meals.findAll();
    }

    @Transactional(readOnly = true)
    public Meal get(UUID id) {
        return meals.findById(id)
                .orElseThrow(() -> new NoSuchElementException("repas inconnu : " + id));
    }
}

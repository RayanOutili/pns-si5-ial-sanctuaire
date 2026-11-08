package sanctuary.backend.care.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MealRepository {

    Meal save(Meal meal);

    Optional<Meal> findById(UUID id);

    List<Meal> findByAnimalId(String animalId);

    List<Meal> findAll();
}

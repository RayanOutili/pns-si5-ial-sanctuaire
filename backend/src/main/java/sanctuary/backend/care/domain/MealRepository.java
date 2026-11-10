package sanctuary.backend.care.domain;

import java.util.List;
import java.util.Set;

/** le domaine dit ce dont il a besoin et l'adaptateur JPA le fournit */
public interface MealRepository {

    // les repas de ces animaux sur la période du plus récent au plus ancien
    List<Meal> findByAnimals(Set<String> animalIds, Period period);

    void save(Meal meal);
}

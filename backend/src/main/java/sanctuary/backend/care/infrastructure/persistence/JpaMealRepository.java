package sanctuary.backend.care.infrastructure.persistence;

import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import sanctuary.backend.care.domain.Meal;
import sanctuary.backend.care.domain.MealRepository;
import sanctuary.backend.care.domain.Period;

/** implémente avec JPA le port défini par le domaine */
@Repository
class JpaMealRepository implements MealRepository {

    private final MealJpaRepository jpa;

    JpaMealRepository(MealJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<Meal> findByAnimals(Set<String> animalIds, Period period) {
        if (animalIds.isEmpty()) {
            return List.of();
        }
        return jpa.findAll(CareSpecifications.<MealEntity>forAnimals(animalIds, period, "mealAt"),
                Sort.by(Sort.Direction.DESC, "mealAt")).stream().map(MealEntity::toDomain).toList();
    }

    @Override
    public void save(Meal meal) {
        jpa.save(MealEntity.from(meal));
    }
}

package sanctuary.backend.care.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import sanctuary.backend.care.domain.Meal;
import sanctuary.backend.care.domain.MealRepository;

@Repository
class JpaMealRepository implements MealRepository {

    private final MealJpaRepository jpa;

    JpaMealRepository(MealJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Meal save(Meal meal) {
        return jpa.save(MealEntity.from(meal)).toDomain();
    }

    @Override
    public Optional<Meal> findById(UUID id) {
        return jpa.findById(id).map(MealEntity::toDomain);
    }

    @Override
    public List<Meal> findByAnimalId(String animalId) {
        return jpa.findByAnimalIdOrderByMealAtDesc(animalId).stream()
                .map(MealEntity::toDomain)
                .toList();
    }

    @Override
    public List<Meal> findAll() {
        return jpa.findAllByOrderByMealAtDesc().stream()
                .map(MealEntity::toDomain)
                .toList();
    }
}

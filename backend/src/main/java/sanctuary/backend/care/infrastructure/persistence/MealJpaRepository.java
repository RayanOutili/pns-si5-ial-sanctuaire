package sanctuary.backend.care.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface MealJpaRepository extends JpaRepository<MealEntity, UUID> {

    List<MealEntity> findByAnimalIdOrderByMealAtDesc(String animalId);

    List<MealEntity> findAllByOrderByMealAtDesc();
}

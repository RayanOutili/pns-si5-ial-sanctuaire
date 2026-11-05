package sanctuary.backend.care.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.care.domain.Eaten;
import sanctuary.backend.care.domain.Meal;

/** la forme d'un repas en base que le domaine ne voit jamais */
@Entity
@Table(schema = "care", name = "meal")
class MealEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id")
    private String animalId;

    private String author;

    @Column(name = "meal_at")
    private Instant mealAt;

    private String food;

    @Column(name = "quantity_grams")
    private double quantityGrams;

    @Enumerated(EnumType.STRING)
    private Eaten eaten;

    protected MealEntity() {

    }

    static MealEntity from(Meal meal) {
        MealEntity entity = new MealEntity();
        entity.id = meal.id();
        entity.animalId = meal.animalId();
        entity.author = meal.author();
        entity.mealAt = meal.mealAt();
        entity.food = meal.food();
        entity.quantityGrams = meal.quantityGrams();
        entity.eaten = meal.eaten();
        return entity;
    }

    Meal toDomain() {
        return new Meal(id, animalId, author, mealAt, food, quantityGrams, eaten);
    }
}

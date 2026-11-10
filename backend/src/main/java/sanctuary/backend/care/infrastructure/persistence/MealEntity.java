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

@Entity
@Table(schema = "care", name = "meal")
public class MealEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id", nullable = false)
    private String animalId;

    @Column(name = "keeper_id", nullable = false)
    private String keeperId;

    @Column(nullable = false)
    private String food;

    @Column(name = "quantity_grams", nullable = false)
    private int quantityGrams;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Eaten eaten;

    @Column(name = "meal_at", nullable = false)
    private Instant mealAt;

    protected MealEntity() {
    }

    public MealEntity(UUID id, String animalId, String keeperId, String food, int quantityGrams, Eaten eaten, Instant mealAt) {
        this.id = id;
        this.animalId = animalId;
        this.keeperId = keeperId;
        this.food = food;
        this.quantityGrams = quantityGrams;
        this.eaten = eaten;
        this.mealAt = mealAt;
    }

    public static MealEntity from(Meal meal) {
        return new MealEntity(
                meal.id(),
                meal.animalId(),
                meal.keeperId(),
                meal.food(),
                meal.quantityGrams(),
                meal.eaten(),
                meal.mealAt()
        );
    }

    public Meal toDomain() {
        return new Meal(
                id,
                animalId,
                keeperId,
                food,
                quantityGrams,
                eaten,
                mealAt
        );
    }
}

package sanctuary.backend.care.api;

import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.care.domain.Meal;

/** Représentation d'un repas renvoyé par l'API */
public record MealView(
        UUID id,
        String animalId,
        String author,
        String keeperId,
        String food,
        int quantityGrams,
        String eaten,
        Instant mealAt
) {
    public static MealView of(Meal m) {
        return new MealView(
                m.id(),
                m.animalId(),
                m.keeperId(),
                m.keeperId(),
                m.food(),
                m.quantityGrams(),
                m.eaten().name(),
                m.mealAt()
        );
    }
}

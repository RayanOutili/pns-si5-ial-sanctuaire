package sanctuary.backend.care.api;

import java.time.Instant;

/** Requête d'enregistrement d'un repas par un soigneur */
public record NewMeal(
        String animalId,
        String author,
        String keeperId,
        String food,
        int quantityGrams,
        String eaten,
        Instant mealAt
) {
}

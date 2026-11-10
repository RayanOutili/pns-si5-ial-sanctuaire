package sanctuary.backend.care.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Meal {

    private final UUID id;
    private final String animalId;
    private final String keeperId;
    private final String food;
    private final int quantityGrams;
    private final Eaten eaten;
    private final Instant mealAt;

    public Meal(UUID id, String animalId, String keeperId, String food, int quantityGrams, Eaten eaten, Instant mealAt) {
        this.id = Objects.requireNonNull(id, "l'identifiant du repas est requis");
        this.animalId = requireNonBlank(animalId, "l'identifiant de l'animal est requis");
        this.keeperId = requireNonBlank(keeperId, "l'identifiant du soigneur est requis");
        this.food = requireNonBlank(food, "l'aliment est requis");
        if (quantityGrams <= 0) {
            throw new IllegalArgumentException("la quantité en grammes doit être strictement positive");
        }
        this.quantityGrams = quantityGrams;
        this.eaten = Objects.requireNonNull(eaten, "le statut de consommation est requis");
        this.mealAt = Objects.requireNonNull(mealAt, "la date du repas est requise");
    }

    public static Meal record(String animalId, String keeperId, String food, int quantityGrams, Eaten eaten, Instant mealAt) {
        return new Meal(UUID.randomUUID(), animalId, keeperId, food, quantityGrams, eaten, mealAt != null ? mealAt : Instant.now());
    }

    public UUID id() {
        return id;
    }

    public String animalId() {
        return animalId;
    }

    public String keeperId() {
        return keeperId;
    }

    public String food() {
        return food;
    }

    public int quantityGrams() {
        return quantityGrams;
    }

    public Eaten eaten() {
        return eaten;
    }

    public Instant mealAt() {
        return mealAt;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}

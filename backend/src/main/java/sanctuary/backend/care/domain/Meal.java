package sanctuary.backend.care.domain;

import java.time.Instant;
import java.util.UUID;

/** un repas donné à un animal avec ce qu'il en a mangé */
public class Meal {

    private final UUID id;
    private final String animalId;
    private final String author;
    private final Instant mealAt;
    private final String food;
    // quantité servie en grammes
    private final double quantityGrams;
    private final Eaten eaten;

    public Meal(UUID id, String animalId, String author, Instant mealAt, String food, double quantityGrams,
                Eaten eaten) {
        this.id = Checks.present(id, "l'identifiant du repas est obligatoire");
        this.animalId = Checks.text(animalId, "l'animal est obligatoire");
        this.author = Checks.text(author, "il faut dire qui a donné le repas");
        this.mealAt = Checks.present(mealAt, "la date du repas est obligatoire");
        this.food = Checks.text(food, "l'aliment est obligatoire");
        if (!(quantityGrams > 0) || Double.isInfinite(quantityGrams)) {
            throw new IllegalArgumentException("la quantité servie doit être un nombre de grammes positif");
        }
        this.quantityGrams = quantityGrams;
        this.eaten = Checks.present(eaten, "il faut dire ce que l'animal a mangé parmi ALL PARTLY NOTHING");
    }

    // un repas nouveau ne peut pas être daté après maintenant
    public static Meal serve(String animalId, String author, Instant mealAt, String food, double quantityGrams,
                             Eaten eaten, Instant now) {
        Instant at = Checks.present(mealAt, "la date du repas est obligatoire");
        if (at.isAfter(now)) {
            throw new IllegalArgumentException("un repas ne peut pas être daté du futur");
        }
        return new Meal(UUID.randomUUID(), animalId, author, at, food, quantityGrams, eaten);
    }

    public UUID id() {
        return id;
    }

    public String animalId() {
        return animalId;
    }

    public String author() {
        return author;
    }

    public Instant mealAt() {
        return mealAt;
    }

    public String food() {
        return food;
    }

    public double quantityGrams() {
        return quantityGrams;
    }

    public Eaten eaten() {
        return eaten;
    }
}

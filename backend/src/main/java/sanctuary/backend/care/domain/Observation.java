package sanctuary.backend.care.domain;

import java.time.Instant;
import java.util.UUID;

/** ce qu'un soigneur remarque sur un animal avec ses mots et qu'il peut signaler au vétérinaire */
public class Observation {

    private final UUID id;
    private final String animalId;
    private final String author;
    private final String text;
    private final Instant observedAt;
    // vides tant que l'observation n'est pas signalée
    private String flaggedBy;
    private Instant flaggedAt;

    public Observation(UUID id, String animalId, String author, String text, Instant observedAt,
                       String flaggedBy, Instant flaggedAt) {
        this.id = Checks.present(id, "l'identifiant de l'observation est obligatoire");
        this.animalId = Checks.text(animalId, "l'animal est obligatoire");
        this.author = Checks.text(author, "il faut dire qui écrit l'observation");
        this.text = Checks.text(text, "le texte de l'observation est obligatoire");
        this.observedAt = Checks.present(observedAt, "la date de l'observation est obligatoire");
        this.flaggedBy = flaggedBy;
        this.flaggedAt = flaggedAt;
    }

    // une observation nouvelle ne peut pas être datée après maintenant
    public static Observation write(String animalId, String author, String text, Instant observedAt, Instant now) {
        Instant at = Checks.present(observedAt, "la date de l'observation est obligatoire");
        if (at.isAfter(now)) {
            throw new IllegalArgumentException("une observation ne peut pas être datée du futur");
        }
        return new Observation(UUID.randomUUID(), animalId, author, text, at, null, null);
    }

    // le soigneur juge que le vétérinaire doit la lire et le domaine annonce l'événement
    public ObservationFlagged flag(String by, Instant at) {
        if (isFlagged()) {
            throw new IllegalStateException("l'observation est déjà signalée au vétérinaire");
        }
        flaggedBy = Checks.text(by, "il faut dire qui signale l'observation");
        flaggedAt = Checks.present(at, "la date du signalement est obligatoire");
        return ObservationFlagged.of(this);
    }

    public boolean isFlagged() {
        return flaggedAt != null;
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

    public String text() {
        return text;
    }

    public Instant observedAt() {
        return observedAt;
    }

    public String flaggedBy() {
        return flaggedBy;
    }

    public Instant flaggedAt() {
        return flaggedAt;
    }
}

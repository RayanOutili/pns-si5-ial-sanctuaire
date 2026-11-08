package sanctuary.backend.care.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Ce qu'un soigneur remarque ou saisit sur un animal au fil de sa journée.
 * Appartient au sous-domaine cœur des Soins quotidiens.
 */
public class Observation {

    private final UUID id;
    private final String animalId;
    private final String keeperId;
    private final ObservationType type;
    private final String content;
    private final Instant recordedAt;
    private boolean flagged;

    public Observation(UUID id, String animalId, String keeperId, ObservationType type,
                       String content, Instant recordedAt, boolean flagged) {
        this.id = Objects.requireNonNull(id, "l'identifiant de l'observation est requis");
        this.animalId = requireNonBlank(animalId, "l'identifiant de l'animal est requis");
        this.keeperId = requireNonBlank(keeperId, "l'identifiant du soigneur est requis");
        this.type = Objects.requireNonNull(type, "le type d'observation est requis");
        this.content = requireNonBlank(content, "le contenu de l'observation ne peut pas être vide");
        this.recordedAt = Objects.requireNonNull(recordedAt, "la date d'enregistrement est requise");
        this.flagged = flagged;
    }

    public static Observation record(String animalId, String keeperId, ObservationType type,
                                    String content, boolean flagged, Instant recordedAt) {
        return new Observation(UUID.randomUUID(), animalId, keeperId, type, content, recordedAt, flagged);
    }

    public static Observation record(String animalId, String keeperId, ObservationType type,
                                    String content, boolean flagged) {
        return record(animalId, keeperId, type, content, flagged, Instant.now());
    }

    public void flag() {
        this.flagged = true;
    }

    public void unflag() {
        this.flagged = false;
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

    public ObservationType type() {
        return type;
    }

    public String content() {
        return content;
    }

    public Instant recordedAt() {
        return recordedAt;
    }

    public boolean isFlagged() {
        return flagged;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}

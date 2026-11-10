package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Observation signalée par un soigneur rattachée au dossier médical */
public class FlaggedObservation {

    private final UUID id;
    private final UUID observationId;
    private final String author;
    private final String text;
    private final Instant observedAt;

    public FlaggedObservation(UUID id, UUID observationId, String author, String text, Instant observedAt) {
        this.id = id != null ? id : UUID.randomUUID();
        this.observationId = Objects.requireNonNull(observationId, "l'identifiant d'observation est requis");
        this.author = Objects.requireNonNull(author, "l'auteur est requis");
        this.text = Objects.requireNonNull(text, "le texte de l'observation est requis");
        this.observedAt = observedAt != null ? observedAt : Instant.now();
    }

    public FlaggedObservation(UUID observationId, String author, String text, Instant observedAt) {
        this(UUID.randomUUID(), observationId, author, text, observedAt);
    }

    public UUID getId() {
        return id;
    }

    public UUID getObservationId() {
        return observationId;
    }

    public String getAuthor() {
        return author;
    }

    public String getText() {
        return text;
    }

    public Instant getObservedAt() {
        return observedAt;
    }
}

package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Entrée du journal clinique de l'animal */
public class JournalEntry {

    private final UUID id;
    private final String by;
    private final JournalAction action;
    private final String targetId;
    private final String summary;
    private final Instant at;

    public JournalEntry(UUID id, String by, JournalAction action, String targetId, String summary, Instant at) {
        this.id = id != null ? id : UUID.randomUUID();
        this.by = Objects.requireNonNull(by, "l'auteur de l'action est requis");
        this.action = Objects.requireNonNull(action, "l'action du journal est requise");
        this.targetId = targetId != null ? targetId : "";
        this.summary = Objects.requireNonNull(summary, "le résumé de l'action est requis");
        this.at = at != null ? at : Instant.now();
    }

    public JournalEntry(String by, JournalAction action, String targetId, String summary, Instant at) {
        this(UUID.randomUUID(), by, action, targetId, summary, at);
    }

    public UUID getId() {
        return id;
    }

    public String getBy() {
        return by;
    }

    public JournalAction getAction() {
        return action;
    }

    public String getTargetId() {
        return targetId;
    }

    public String getSummary() {
        return summary;
    }

    public Instant getAt() {
        return at;
    }
}

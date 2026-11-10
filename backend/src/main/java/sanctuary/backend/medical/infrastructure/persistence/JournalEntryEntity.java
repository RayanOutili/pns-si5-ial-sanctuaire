package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import sanctuary.backend.medical.domain.JournalAction;
import sanctuary.backend.medical.domain.JournalEntry;

@Entity
@Table(schema = "medical", name = "journal_entry")
public class JournalEntryEntity {

    @Id
    private UUID id;

    @Column(name = "performed_by", nullable = false)
    private String performedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JournalAction action;

    @Column(name = "target_id", nullable = false)
    private String targetId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String summary;

    @Column(name = "at", nullable = false)
    private Instant at;

    protected JournalEntryEntity() {
    }

    public JournalEntryEntity(UUID id, String performedBy, JournalAction action, String targetId, String summary, Instant at) {
        this.id = id;
        this.performedBy = performedBy;
        this.action = action;
        this.targetId = targetId;
        this.summary = summary;
        this.at = at;
    }

    public static JournalEntryEntity from(JournalEntry entry) {
        return new JournalEntryEntity(
                entry.getId(),
                entry.getBy(),
                entry.getAction(),
                entry.getTargetId(),
                entry.getSummary(),
                entry.getAt()
        );
    }

    public JournalEntry toDomain() {
        return new JournalEntry(
                id,
                performedBy,
                action,
                targetId,
                summary,
                at
        );
    }

    public UUID getId() {
        return id;
    }

    public String getPerformedBy() {
        return performedBy;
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

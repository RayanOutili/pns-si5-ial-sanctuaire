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

/** la forme d'une trace du journal en base que le domaine ne voit jamais */
@Entity
@Table(schema = "medical", name = "journal_entry")
class JournalEntryEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id")
    private String animalId;

    @Column(name = "done_by")
    private String doneBy;

    @Enumerated(EnumType.STRING)
    private JournalAction action;

    @Column(name = "target_id")
    private UUID targetId;

    private String summary;

    @Column(name = "done_at")
    private Instant doneAt;

    protected JournalEntryEntity() {

    }

    static JournalEntryEntity from(String animalId, JournalEntry entry) {
        JournalEntryEntity entity = new JournalEntryEntity();
        entity.id = entry.id();
        entity.animalId = animalId;
        entity.doneBy = entry.by();
        entity.action = entry.action();
        entity.targetId = entry.targetId();
        entity.summary = entry.summary();
        entity.doneAt = entry.at();
        return entity;
    }

    JournalEntry toDomain() {
        return new JournalEntry(id, doneBy, action, targetId, summary, doneAt);
    }
}

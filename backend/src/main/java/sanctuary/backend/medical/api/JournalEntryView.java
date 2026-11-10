package sanctuary.backend.medical.api;

import java.time.Instant;
import sanctuary.backend.medical.domain.JournalEntry;

public record JournalEntryView(
        String id,
        String by,
        String action,
        String targetId,
        String summary,
        Instant at
) {
    public static JournalEntryView of(JournalEntry j) {
        return new JournalEntryView(
                j.getId().toString(),
                j.getBy(),
                j.getAction().name(),
                j.getTargetId(),
                j.getSummary(),
                j.getAt()
        );
    }
}

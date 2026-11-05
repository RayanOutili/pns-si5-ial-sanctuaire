package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.util.UUID;

/** une trace dans le journal des modifications qui dit qui a fait quoi et quand */
public record JournalEntry(UUID id, String by, JournalAction action, UUID targetId, String summary, Instant at) {

    public JournalEntry {
        Checks.present(id, "l'identifiant de l'entrée du journal est obligatoire");
        Checks.text(by, "il faut dire qui modifie le dossier");
        Checks.present(action, "l'action du journal est obligatoire");
        Checks.present(targetId, "l'élément modifié est obligatoire");
        Checks.text(summary, "le résumé de la modification est obligatoire");
        Checks.present(at, "la date de la modification est obligatoire");
    }

    static JournalEntry of(String by, JournalAction action, UUID targetId, String summary, Instant at) {
        return new JournalEntry(UUID.randomUUID(), by, action, targetId, summary, at);
    }
}

package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.util.UUID;

/** l'examen d'un animal par un vétérinaire avec son diagnostic */
public class Consultation {

    private final UUID id;
    private final String veterinarian;
    private final String diagnosis;
    // facultatif
    private final String notes;
    private final Instant consultedAt;

    public Consultation(UUID id, String veterinarian, String diagnosis, String notes, Instant consultedAt) {
        this.id = Checks.present(id, "l'identifiant de la consultation est obligatoire");
        this.veterinarian = Checks.text(veterinarian, "une consultation a un vétérinaire");
        this.diagnosis = Checks.text(diagnosis, "une consultation a un diagnostic");
        this.notes = notes == null || notes.isBlank() ? null : notes.strip();
        this.consultedAt = Checks.present(consultedAt, "la date de la consultation est obligatoire");
    }

    public UUID id() {
        return id;
    }

    public String veterinarian() {
        return veterinarian;
    }

    public String diagnosis() {
        return diagnosis;
    }

    public String notes() {
        return notes;
    }

    public Instant consultedAt() {
        return consultedAt;
    }
}

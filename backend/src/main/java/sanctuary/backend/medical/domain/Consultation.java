package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Entité du domaine représentant une consultation vétérinaire */
public class Consultation {

    private final UUID id;
    private final String animalId;
    private final String veterinarian;
    private final String diagnosis;
    private final String notes;
    private final Instant consultedAt;

    public Consultation(UUID id, String animalId, String veterinarian, String diagnosis, String notes, Instant consultedAt) {
        this.id = id != null ? id : UUID.randomUUID();
        this.animalId = Objects.requireNonNull(animalId, "l'identifiant de l'animal est requis");
        this.veterinarian = veterinarian != null && !veterinarian.isBlank() ? veterinarian.trim() : "lea";
        this.diagnosis = Objects.requireNonNull(diagnosis, "le diagnostic de la consultation est requis");
        this.notes = notes != null ? notes : "";
        this.consultedAt = consultedAt != null ? consultedAt : Instant.now();
    }

    public Consultation(String animalId, String description) {
        this(UUID.randomUUID(), animalId, "lea", description, "", Instant.now());
    }

    public Consultation(String animalId, String veterinarian, String diagnosis) {
        this(UUID.randomUUID(), animalId, veterinarian, diagnosis, "", Instant.now());
    }

    public Consultation(String animalId, String veterinarian, String diagnosis, String notes) {
        this(UUID.randomUUID(), animalId, veterinarian, diagnosis, notes, Instant.now());
    }

    public UUID getId() {
        return id;
    }

    public String getAnimalId() {
        return animalId;
    }

    public String getVeterinarian() {
        return veterinarian;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public String getNotes() {
        return notes;
    }

    public String getDescription() {
        if (notes == null || notes.isBlank()) {
            return diagnosis;
        }
        return diagnosis + " - " + notes;
    }

    public Instant getConsultedAt() {
        return consultedAt;
    }
}

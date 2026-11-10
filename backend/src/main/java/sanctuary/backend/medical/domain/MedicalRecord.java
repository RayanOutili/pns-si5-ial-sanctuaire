package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;

/**
 * Agrégat racine du Dossier Médical (un dossier par animal).
 * Encapsule ses consultations, ses traitements, ses observations signalées et son journal clinique.
 */
public class MedicalRecord {

    private final UUID id;
    private final String animalId;
    private final List<Consultation> consultations;
    private final List<Treatment> treatments;
    private final List<FlaggedObservation> flaggedObservations;
    private final List<JournalEntry> journal;

    public MedicalRecord(UUID id, String animalId, List<Consultation> consultations,
                         List<Treatment> treatments, List<FlaggedObservation> flaggedObservations,
                         List<JournalEntry> journal) {
        this.id = id != null ? id : UUID.randomUUID();
        this.animalId = Objects.requireNonNull(animalId, "l'identifiant de l'animal est requis");
        this.consultations = consultations != null ? new ArrayList<>(consultations) : new ArrayList<>();
        this.treatments = treatments != null ? new ArrayList<>(treatments) : new ArrayList<>();
        this.flaggedObservations = flaggedObservations != null ? new ArrayList<>(flaggedObservations) : new ArrayList<>();
        this.journal = journal != null ? new ArrayList<>(journal) : new ArrayList<>();
    }

    public MedicalRecord(UUID id, String animalId, List<Consultation> consultations,
                         List<Treatment> treatments, List<FlaggedObservation> flaggedObservations) {
        this(id, animalId, consultations, treatments, flaggedObservations, new ArrayList<>());
    }

    public MedicalRecord(String animalId, List<Consultation> consultations, List<Treatment> treatments) {
        this(UUID.randomUUID(), animalId, consultations, treatments, new ArrayList<>(), new ArrayList<>());
    }

    public MedicalRecord(String animalId) {
        this(UUID.randomUUID(), animalId, new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }

    // Partie métier

    public void addConsultation(Consultation consultation) {
        Objects.requireNonNull(consultation, "la consultation ne peut pas être nulle");
        this.consultations.add(consultation);
        this.journal.add(new JournalEntry(
                UUID.randomUUID(),
                consultation.getVeterinarian(),
                JournalAction.CONSULTATION_ADDED,
                consultation.getId().toString(),
                consultation.getDiagnosis(),
                consultation.getConsultedAt()
        ));
    }

    public void addTreatment(Treatment treatment) {
        Objects.requireNonNull(treatment, "le traitement ne peut pas être nul");
        this.treatments.add(treatment);
        Instant at = treatment.getStartDate().atStartOfDay().toInstant(ZoneOffset.UTC);
        this.journal.add(new JournalEntry(
                UUID.randomUUID(),
                treatment.getPrescribedBy(),
                JournalAction.TREATMENT_STARTED,
                treatment.getId().toString(),
                treatment.getName() + " (" + treatment.getDosage() + ")",
                at
        ));
    }

    public void closeTreatment(UUID treatmentId, String by, LocalDate endDate) {
        Treatment treatment = treatments.stream()
                .filter(t -> t.getId().equals(treatmentId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("traitement inconnu : " + treatmentId));

        LocalDate closeDate = endDate != null ? endDate : LocalDate.now();
        treatment.finishTreatment(closeDate);

        String author = by != null && !by.isBlank() ? by.trim() : "lea";
        Instant at = closeDate.atStartOfDay().toInstant(ZoneOffset.UTC);
        this.journal.add(new JournalEntry(
                UUID.randomUUID(),
                author,
                JournalAction.TREATMENT_CLOSED,
                treatmentId.toString(),
                treatment.getName() + " clôturé",
                at
        ));
    }

    public void attachObservation(FlaggedObservation observation) {
        Objects.requireNonNull(observation, "l'observation ne peut pas être nulle");
        this.flaggedObservations.add(observation);
        this.journal.add(new JournalEntry(
                UUID.randomUUID(),
                observation.getAuthor(),
                JournalAction.OBSERVATION_ATTACHED,
                observation.getObservationId().toString(),
                observation.getText(),
                observation.getObservedAt()
        ));
    }

    public List<Treatment> activeTreatments() {
        return this.treatments.stream().filter(Treatment::isOngoing).toList();
    }

    public List<Treatment> finishedTreatments() {
        return this.treatments.stream().filter(t -> !t.isOngoing()).toList();
    }

    // Getters

    public UUID getId() {
        return id;
    }

    public String getAnimalId() {
        return animalId;
    }

    public List<Consultation> getConsultations() {
        return Collections.unmodifiableList(consultations);
    }

    public List<Treatment> getTreatments() {
        return Collections.unmodifiableList(treatments);
    }

    public List<FlaggedObservation> getFlaggedObservations() {
        return Collections.unmodifiableList(flaggedObservations);
    }

    public List<JournalEntry> getJournal() {
        return Collections.unmodifiableList(journal);
    }
}

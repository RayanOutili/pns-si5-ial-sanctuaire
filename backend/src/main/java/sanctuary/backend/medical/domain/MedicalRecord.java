package sanctuary.backend.medical.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * le dossier médical d'un animal et l'agrégat qui regroupe ses consultations et ses traitements
 * et ses observations signalées
 * on ne le modifie qu'en passant par lui et chaque écriture ajoute sa trace au journal dans le même geste
 */
public class MedicalRecord {

    private final String animalId;
    private final List<Consultation> consultations;
    private final List<Treatment> treatments;
    private final List<FlaggedObservation> flaggedObservations;
    private final List<JournalEntry> journal;

    public MedicalRecord(String animalId, List<Consultation> consultations, List<Treatment> treatments,
                         List<FlaggedObservation> flaggedObservations, List<JournalEntry> journal) {
        this.animalId = Checks.text(animalId, "l'animal est obligatoire");
        this.consultations = new ArrayList<>(consultations);
        this.treatments = new ArrayList<>(treatments);
        this.flaggedObservations = new ArrayList<>(flaggedObservations);
        this.journal = new ArrayList<>(journal);
    }

    // un animal sans rien d'écrit a quand même un dossier vide
    public static MedicalRecord emptyFor(String animalId) {
        return new MedicalRecord(animalId, List.of(), List.of(), List.of(), List.of());
    }

    // sans date de consultation le dossier prend l'instant présent
    public Consultation addConsultation(String veterinarian, String diagnosis, String notes, Instant consultedAt,
                                        Instant now) {
        Instant at = consultedAt == null ? now : consultedAt;
        if (at.isAfter(now)) {
            throw new IllegalArgumentException("une consultation ne peut pas être datée du futur");
        }
        Consultation consultation = new Consultation(UUID.randomUUID(), veterinarian, diagnosis, notes, at);
        consultations.add(consultation);
        journal.add(JournalEntry.of(consultation.veterinarian(), JournalAction.CONSULTATION_ADDED,
                consultation.id(), "consultation ajoutée avec le diagnostic " + consultation.diagnosis(), now));
        return consultation;
    }

    // le traitement peut se rattacher à une consultation mais seulement de ce dossier
    public Treatment startTreatment(String by, String name, String dosage, UUID consultationId, LocalDate startDate,
                                    LocalDate plannedEndDate, Instant now) {
        if (consultationId != null && consultations.stream().noneMatch(c -> c.id().equals(consultationId))) {
            throw new IllegalArgumentException("la consultation " + consultationId + " n'est pas dans ce dossier");
        }
        Treatment treatment = Treatment.start(by, name, dosage, consultationId, startDate, plannedEndDate);
        treatments.add(treatment);
        journal.add(JournalEntry.of(treatment.prescribedBy(), JournalAction.TREATMENT_STARTED, treatment.id(),
                "traitement commencé " + treatment.name(), now));
        return treatment;
    }

    public Treatment closeTreatment(UUID treatmentId, String by, LocalDate endDate, Instant now) {
        Treatment treatment = treatments.stream().filter(t -> t.id().equals(treatmentId)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("traitement inconnu " + treatmentId));
        treatment.close(by, endDate, now);
        journal.add(JournalEntry.of(treatment.closedBy(), JournalAction.TREATMENT_CLOSED, treatment.id(),
                "traitement clôturé " + treatment.name(), now));
        return treatment;
    }

    // renvoie faux quand l'observation est déjà dans le dossier car un événement peut arriver deux fois
    public boolean attachObservation(FlaggedObservation observation, Instant now) {
        if (flaggedObservations.stream().anyMatch(o -> o.observationId().equals(observation.observationId()))) {
            return false;
        }
        flaggedObservations.add(observation);
        journal.add(JournalEntry.of(observation.flaggedBy(), JournalAction.OBSERVATION_ATTACHED,
                observation.observationId(), "observation de " + observation.author() + " signalée et ajoutée", now));
        return true;
    }

    public String animalId() {
        return animalId;
    }

    // de la plus récente à la plus ancienne
    public List<Consultation> consultations() {
        return consultations.stream().sorted(Comparator.comparing(Consultation::consultedAt).reversed()).toList();
    }

    // les traitements pas encore clôturés du début le plus récent au plus ancien
    public List<Treatment> activeTreatments() {
        return treatments.stream().filter(t -> !t.isClosed())
                .sorted(Comparator.comparing(Treatment::startDate).reversed()).toList();
    }

    // les traitements clôturés du début le plus récent au plus ancien
    public List<Treatment> finishedTreatments() {
        return treatments.stream().filter(Treatment::isClosed)
                .sorted(Comparator.comparing(Treatment::startDate).reversed()).toList();
    }

    public List<FlaggedObservation> flaggedObservations() {
        return flaggedObservations.stream()
                .sorted(Comparator.comparing(FlaggedObservation::observedAt).reversed()).toList();
    }

    // de la modification la plus récente à la plus ancienne
    public List<JournalEntry> journal() {
        return journal.stream().sorted(Comparator.comparing(JournalEntry::at).reversed()).toList();
    }

    // tout le contenu dans l'ordre d'écriture pour que la base enregistre le dossier entier
    public List<Consultation> allConsultations() {
        return List.copyOf(consultations);
    }

    public List<Treatment> allTreatments() {
        return List.copyOf(treatments);
    }

    public List<FlaggedObservation> allFlaggedObservations() {
        return List.copyOf(flaggedObservations);
    }

    public List<JournalEntry> allJournal() {
        return List.copyOf(journal);
    }
}

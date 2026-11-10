package sanctuary.backend.medical.infrastructure.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import sanctuary.backend.medical.domain.MedicalRecord;

@Entity
@Table(schema = "medical", name = "medical_record")
public class MedicalRecordEntity {

    @Id
    private UUID id;

    @Column(name = "animal_id", nullable = false, unique = true)
    private String animalId;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "medical_record_id")
    private List<ConsultationEntity> consultations = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "medical_record_id")
    private List<TreatmentEntity> treatments = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "medical_record_id")
    private List<FlaggedObservationEntity> flaggedObservations = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "medical_record_id")
    private List<JournalEntryEntity> journal = new ArrayList<>();

    protected MedicalRecordEntity() {
    }

    public MedicalRecordEntity(UUID id, String animalId, List<ConsultationEntity> consultations,
                               List<TreatmentEntity> treatments, List<FlaggedObservationEntity> flaggedObservations,
                               List<JournalEntryEntity> journal) {
        this.id = id;
        this.animalId = animalId;
        this.consultations = consultations != null ? consultations : new ArrayList<>();
        this.treatments = treatments != null ? treatments : new ArrayList<>();
        this.flaggedObservations = flaggedObservations != null ? flaggedObservations : new ArrayList<>();
        this.journal = journal != null ? journal : new ArrayList<>();
    }

    public static MedicalRecordEntity from(MedicalRecord record) {
        List<ConsultationEntity> cEntities = record.getConsultations().stream()
                .map(ConsultationEntity::from)
                .toList();
        List<TreatmentEntity> tEntities = record.getTreatments().stream()
                .map(TreatmentEntity::from)
                .toList();
        List<FlaggedObservationEntity> oEntities = record.getFlaggedObservations().stream()
                .map(FlaggedObservationEntity::from)
                .toList();
        List<JournalEntryEntity> jEntities = record.getJournal().stream()
                .map(JournalEntryEntity::from)
                .toList();

        return new MedicalRecordEntity(
                record.getId(),
                record.getAnimalId(),
                new ArrayList<>(cEntities),
                new ArrayList<>(tEntities),
                new ArrayList<>(oEntities),
                new ArrayList<>(jEntities)
        );
    }

    public MedicalRecord toDomain() {
        return new MedicalRecord(
                id,
                animalId,
                consultations.stream().map(ConsultationEntity::toDomain).toList(),
                treatments.stream().map(TreatmentEntity::toDomain).toList(),
                flaggedObservations.stream().map(FlaggedObservationEntity::toDomain).toList(),
                journal.stream().map(JournalEntryEntity::toDomain).toList()
        );
    }

    public UUID getId() {
        return id;
    }

    public String getAnimalId() {
        return animalId;
    }

    public List<ConsultationEntity> getConsultations() {
        return consultations;
    }

    public List<TreatmentEntity> getTreatments() {
        return treatments;
    }

    public List<FlaggedObservationEntity> getFlaggedObservations() {
        return flaggedObservations;
    }

    public List<JournalEntryEntity> getJournal() {
        return journal;
    }
}

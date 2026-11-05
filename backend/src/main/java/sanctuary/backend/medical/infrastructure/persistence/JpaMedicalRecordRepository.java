package sanctuary.backend.medical.infrastructure.persistence;

import java.time.Instant;
import org.springframework.stereotype.Repository;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

/** implémente avec JPA le port défini par le domaine et enregistre le dossier comme un tout */
@Repository
class JpaMedicalRecordRepository implements MedicalRecordRepository {

    private final MedicalRecordJpaRepository roots;
    private final ConsultationJpaRepository consultations;
    private final TreatmentJpaRepository treatments;
    private final FlaggedObservationJpaRepository flaggedObservations;
    private final JournalEntryJpaRepository journal;

    JpaMedicalRecordRepository(MedicalRecordJpaRepository roots, ConsultationJpaRepository consultations,
                               TreatmentJpaRepository treatments,
                               FlaggedObservationJpaRepository flaggedObservations,
                               JournalEntryJpaRepository journal) {
        this.roots = roots;
        this.consultations = consultations;
        this.treatments = treatments;
        this.flaggedObservations = flaggedObservations;
        this.journal = journal;
    }

    @Override
    public MedicalRecord load(String animalId) {
        // on lit la racine ici pour que sa version soit celle du moment de la lecture
        roots.findById(animalId);
        return new MedicalRecord(animalId,
                consultations.findByAnimalId(animalId).stream().map(ConsultationEntity::toDomain).toList(),
                treatments.findByAnimalId(animalId).stream().map(TreatmentEntity::toDomain).toList(),
                flaggedObservations.findByAnimalId(animalId).stream().map(FlaggedObservationEntity::toDomain)
                        .toList(),
                journal.findByAnimalId(animalId).stream().map(JournalEntryEntity::toDomain).toList());
    }

    // dans la transaction du cas d'usage les éléments déjà chargés sont connus de JPA donc seuls les nouveaux et les traitements clôturés écrivent
    @Override
    public void save(MedicalRecord record) {
        String animalId = record.animalId();
        Instant now = Instant.now();
        MedicalRecordEntity root = roots.findById(animalId).orElseGet(() -> new MedicalRecordEntity(animalId, now));
        root.touch(now);
        // la racine passe en premier à cause des clés étrangères des autres tables
        roots.save(root);
        consultations.saveAll(record.allConsultations().stream()
                .map(consultation -> ConsultationEntity.from(animalId, consultation)).toList());
        treatments.saveAll(record.allTreatments().stream()
                .map(treatment -> TreatmentEntity.from(animalId, treatment)).toList());
        flaggedObservations.saveAll(record.allFlaggedObservations().stream()
                .map(observation -> FlaggedObservationEntity.from(animalId, observation)).toList());
        journal.saveAll(record.allJournal().stream().map(entry -> JournalEntryEntity.from(animalId, entry)).toList());
    }
}

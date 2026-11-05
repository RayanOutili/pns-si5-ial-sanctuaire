package sanctuary.backend.medical.application;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.medical.domain.Consultation;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

/**
 * le vétérinaire ajoute une consultation au dossier d'un animal
 * le vétérinaire viendra du jeton de connexion quand l'authentification sera en place
 */
@Service
public class RecordConsultation {

    private final MedicalRecordRepository records;
    private final MedicalAnimals animals;

    public RecordConsultation(MedicalRecordRepository records, MedicalAnimals animals) {
        this.records = records;
        this.animals = animals;
    }

    @Transactional
    public Consultation handle(String animalId, String veterinarian, String diagnosis, String notes,
                               Instant consultedAt) {
        animals.requireAnimal(animalId);
        MedicalRecord record = records.load(animalId);
        Consultation consultation = record.addConsultation(veterinarian, diagnosis, notes, consultedAt,
                Instant.now());
        records.save(record);
        return consultation;
    }
}

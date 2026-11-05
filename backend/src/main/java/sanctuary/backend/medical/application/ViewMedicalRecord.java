package sanctuary.backend.medical.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

/** le dossier complet d'un animal pour le vétérinaire */
@Service
public class ViewMedicalRecord {

    private final MedicalRecordRepository records;
    private final MedicalAnimals animals;

    public ViewMedicalRecord(MedicalRecordRepository records, MedicalAnimals animals) {
        this.records = records;
        this.animals = animals;
    }

    @Transactional(readOnly = true)
    public MedicalRecord of(String animalId) {
        animals.requireAnimal(animalId);
        return records.load(animalId);
    }
}

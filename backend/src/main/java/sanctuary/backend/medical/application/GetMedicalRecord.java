package sanctuary.backend.medical.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

@Service
public class GetMedicalRecord {

    private final MedicalRecordRepository medicalRecords;

    public GetMedicalRecord(MedicalRecordRepository medicalRecords) {
        this.medicalRecords = medicalRecords;
    }

    @Transactional(readOnly = true)
    public MedicalRecord handle(String animalId) {
        return medicalRecords.findByAnimalId(animalId)
                .orElseGet(() -> new MedicalRecord(animalId));
    }
}

package sanctuary.backend.medical.application;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.medical.domain.Consultation;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

@Service
public class AddConsultation {

    private final MedicalRecordRepository medicalRecords;

    public AddConsultation(MedicalRecordRepository medicalRecords) {
        this.medicalRecords = medicalRecords;
    }

    @Transactional
    public Consultation handle(String animalId, String veterinarian, String diagnosis, String notes, Instant consultedAt) {
        MedicalRecord record = medicalRecords.findByAnimalId(animalId)
                .orElseGet(() -> new MedicalRecord(animalId));

        Consultation consultation = new Consultation(
                null,
                animalId,
                veterinarian,
                diagnosis,
                notes,
                consultedAt != null ? consultedAt : Instant.now()
        );

        record.addConsultation(consultation);
        medicalRecords.save(record);
        return consultation;
    }
}

package sanctuary.backend.medical.application;

import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;
import sanctuary.backend.medical.domain.Treatment;

@Service
public class AddTreatment {

    private final MedicalRecordRepository medicalRecords;

    public AddTreatment(MedicalRecordRepository medicalRecords) {
        this.medicalRecords = medicalRecords;
    }

    @Transactional
    public Treatment handle(String animalId, String prescribedBy, String name, String dosage,
                           UUID consultationId, LocalDate startDate, LocalDate plannedEndDate) {
        MedicalRecord record = medicalRecords.findByAnimalId(animalId)
                .orElseGet(() -> new MedicalRecord(animalId));

        Treatment treatment = new Treatment(
                null,
                animalId,
                prescribedBy,
                name,
                dosage,
                null,
                consultationId,
                startDate != null ? startDate : LocalDate.now(),
                plannedEndDate,
                null,
                true
        );

        record.addTreatment(treatment);
        medicalRecords.save(record);
        return treatment;
    }
}

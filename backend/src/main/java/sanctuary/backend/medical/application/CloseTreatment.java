package sanctuary.backend.medical.application;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;
import sanctuary.backend.medical.domain.Treatment;

@Service
public class CloseTreatment {

    private final MedicalRecordRepository medicalRecords;

    public CloseTreatment(MedicalRecordRepository medicalRecords) {
        this.medicalRecords = medicalRecords;
    }

    @Transactional
    public Treatment handle(String animalId, UUID treatmentId, String by, LocalDate endDate) {
        MedicalRecord record = medicalRecords.findByAnimalId(animalId)
                .orElseThrow(() -> new NoSuchElementException("dossier médical inconnu pour l'animal " + animalId));

        record.closeTreatment(treatmentId, by, endDate);
        medicalRecords.save(record);

        return record.getTreatments().stream()
                .filter(t -> t.getId().equals(treatmentId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("traitement inconnu : " + treatmentId));
    }
}

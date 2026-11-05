package sanctuary.backend.medical.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;
import sanctuary.backend.medical.domain.Treatment;

/**
 * le vétérinaire prescrit un traitement puis le clôture quand il est terminé
 * le vétérinaire viendra du jeton de connexion quand l'authentification sera en place
 */
@Service
public class ManageTreatment {

    private final MedicalRecordRepository records;
    private final MedicalAnimals animals;

    public ManageTreatment(MedicalRecordRepository records, MedicalAnimals animals) {
        this.records = records;
        this.animals = animals;
    }

    // sans date de début le traitement commence aujourd'hui
    @Transactional
    public Treatment start(String animalId, String prescribedBy, String name, String dosage, UUID consultationId,
                           LocalDate startDate, LocalDate plannedEndDate) {
        animals.requireAnimal(animalId);
        MedicalRecord record = records.load(animalId);
        Treatment treatment = record.startTreatment(prescribedBy, name, dosage, consultationId,
                startDate == null ? LocalDate.now() : startDate, plannedEndDate, Instant.now());
        records.save(record);
        return treatment;
    }

    // sans date de fin le traitement s'arrête aujourd'hui
    @Transactional
    public Treatment close(String animalId, UUID treatmentId, String by, LocalDate endDate) {
        animals.requireAnimal(animalId);
        MedicalRecord record = records.load(animalId);
        Treatment treatment = record.closeTreatment(treatmentId, by, endDate == null ? LocalDate.now() : endDate,
                Instant.now());
        records.save(record);
        return treatment;
    }
}

package sanctuary.backend.medical.domain;

import java.util.Optional;
import java.util.UUID;

/** Port de persistance défini par le domaine pour l'agrégat MedicalRecord */
public interface MedicalRecordRepository {

    MedicalRecord save(MedicalRecord record);

    Optional<MedicalRecord> findByAnimalId(String animalId);

    Optional<MedicalRecord> findById(UUID id);

    boolean existsByAnimalId(String animalId);
}

package sanctuary.backend.medical.domain;

/** le domaine dit ce dont il a besoin et l'adaptateur JPA le fournit */
public interface MedicalRecordRepository {

    // un animal sans dossier en base reçoit un dossier vide
    MedicalRecord load(String animalId);

    void save(MedicalRecord record);
}

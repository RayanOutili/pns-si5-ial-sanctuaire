package sanctuary.backend.medical.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import sanctuary.backend.medical.domain.MedicalRecord;
import sanctuary.backend.medical.domain.MedicalRecordRepository;

@Repository
class JpaMedicalRecordRepository implements MedicalRecordRepository {

    private final MedicalRecordJpaRepository jpa;

    JpaMedicalRecordRepository(MedicalRecordJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public MedicalRecord save(MedicalRecord record) {
        MedicalRecordEntity entity = MedicalRecordEntity.from(record);
        return jpa.save(entity).toDomain();
    }

    @Override
    public Optional<MedicalRecord> findByAnimalId(String animalId) {
        return jpa.findByAnimalId(animalId).map(MedicalRecordEntity::toDomain);
    }

    @Override
    public Optional<MedicalRecord> findById(UUID id) {
        return jpa.findById(id).map(MedicalRecordEntity::toDomain);
    }

    @Override
    public boolean existsByAnimalId(String animalId) {
        return jpa.existsByAnimalId(animalId);
    }
}

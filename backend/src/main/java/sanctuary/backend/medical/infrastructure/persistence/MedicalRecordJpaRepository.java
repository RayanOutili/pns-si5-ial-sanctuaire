package sanctuary.backend.medical.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

interface MedicalRecordJpaRepository extends JpaRepository<MedicalRecordEntity, String> {
}

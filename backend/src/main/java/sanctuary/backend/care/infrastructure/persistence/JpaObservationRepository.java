package sanctuary.backend.care.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationRepository;

@Repository
class JpaObservationRepository implements ObservationRepository {

    private final ObservationJpaRepository jpa;

    JpaObservationRepository(ObservationJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Observation save(Observation observation) {
        ObservationEntity entity = ObservationEntity.from(observation);
        return jpa.save(entity).toDomain();
    }

    @Override
    public Optional<Observation> findById(UUID id) {
        return jpa.findById(id).map(ObservationEntity::toDomain);
    }

    @Override
    public List<Observation> findByAnimalId(String animalId) {
        return jpa.findByAnimalIdOrderByRecordedAtDesc(animalId).stream()
                .map(ObservationEntity::toDomain)
                .toList();
    }

    @Override
    public List<Observation> findAll() {
        return jpa.findAllByOrderByRecordedAtDesc().stream()
                .map(ObservationEntity::toDomain)
                .toList();
    }
}

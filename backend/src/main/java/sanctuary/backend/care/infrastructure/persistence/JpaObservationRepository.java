package sanctuary.backend.care.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.care.domain.Period;

/** implémente avec JPA le port défini par le domaine */
@Repository
class JpaObservationRepository implements ObservationRepository {

    private final ObservationJpaRepository jpa;

    JpaObservationRepository(ObservationJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Observation> findById(UUID id) {
        return jpa.findById(id).map(ObservationEntity::toDomain);
    }

    @Override
    public List<Observation> findByAnimals(Set<String> animalIds, Period period) {
        if (animalIds.isEmpty()) {
            return List.of();
        }
        return jpa.findAll(CareSpecifications.<ObservationEntity>forAnimals(animalIds, period, "observedAt"),
                Sort.by(Sort.Direction.DESC, "observedAt")).stream().map(ObservationEntity::toDomain).toList();
    }

    @Override
    public void save(Observation observation) {
        jpa.save(ObservationEntity.from(observation));
    }
}

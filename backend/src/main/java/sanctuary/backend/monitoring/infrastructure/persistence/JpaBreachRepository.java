package sanctuary.backend.monitoring.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import sanctuary.backend.monitoring.domain.Breach;
import sanctuary.backend.monitoring.domain.BreachRepository;
import sanctuary.backend.monitoring.domain.Subject;

/** implémente avec JPA le port des dépassements défini par le domaine */
@Repository
class JpaBreachRepository implements BreachRepository {

    private final BreachJpaRepository jpa;

    JpaBreachRepository(BreachJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Optional<Breach> find(Subject subject, String quantity) {
        return jpa.findById(key(subject, quantity)).map(BreachEntity::toDomain);
    }

    @Override
    public void save(Breach breach) {
        jpa.save(BreachEntity.from(breach));
    }

    @Override
    public void delete(Subject subject, String quantity) {
        jpa.deleteById(key(subject, quantity));
    }

    @Override
    public List<Breach> findAll() {
        return jpa.findAll().stream().map(BreachEntity::toDomain).toList();
    }

    private static NormalRangeEntity.Key key(Subject subject, String quantity) {
        return new NormalRangeEntity.Key(subject.type(), subject.id(), quantity);
    }
}

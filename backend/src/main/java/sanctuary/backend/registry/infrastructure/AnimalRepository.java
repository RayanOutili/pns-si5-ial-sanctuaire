package sanctuary.backend.registry.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import sanctuary.backend.registry.domain.Animal;

public interface AnimalRepository extends JpaRepository<Animal, String> {
}

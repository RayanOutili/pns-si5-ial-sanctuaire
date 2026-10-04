package sanctuary.backend.registry.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import sanctuary.backend.registry.domain.Enclosure;

public interface EnclosureRepository extends JpaRepository<Enclosure, String> {
}

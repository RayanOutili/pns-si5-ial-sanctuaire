package sanctuary.backend.registry.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;
import sanctuary.backend.registry.domain.Sensor;

public interface SensorRepository extends JpaRepository<Sensor, String> {
}

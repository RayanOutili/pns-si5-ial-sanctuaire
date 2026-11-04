package sanctuary.backend.registry.infrastructure;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import sanctuary.backend.registry.domain.Sensor;

public interface SensorRepository extends JpaRepository<Sensor, String> {

    List<Sensor> findBySubjectTypeAndSubjectId(String subjectType, String subjectId);
}

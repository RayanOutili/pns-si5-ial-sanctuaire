package sanctuary.backend.registry.infrastructure;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import sanctuary.backend.registry.domain.AnimalAssignment;

public interface AnimalAssignmentRepository extends JpaRepository<AnimalAssignment, Long> {

    Optional<AnimalAssignment> findByAnimalIdAndEndDateIsNull(String animalId);

    List<AnimalAssignment> findByEnclosureIdAndEndDateIsNull(String enclosureId);

    long countByEnclosureIdAndEndDateIsNull(String enclosureId);

    List<AnimalAssignment> findByAnimalIdOrderByStartDateDesc(String animalId);
}

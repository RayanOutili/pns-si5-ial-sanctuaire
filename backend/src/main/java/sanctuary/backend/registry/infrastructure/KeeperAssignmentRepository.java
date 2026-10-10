package sanctuary.backend.registry.infrastructure;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import sanctuary.backend.registry.domain.KeeperAssignment;

public interface KeeperAssignmentRepository extends JpaRepository<KeeperAssignment, Long> {

    Optional<KeeperAssignment> findByKeeperIdAndEnclosureIdAndEndDateIsNull(String keeperId, String enclosureId);

    List<KeeperAssignment> findByEnclosureIdAndEndDateIsNull(String enclosureId);

    List<KeeperAssignment> findByKeeperIdAndEndDateIsNull(String keeperId);
}

package sanctuary.backend.registry.application;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.registry.domain.KeeperAssignment;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;
import sanctuary.backend.registry.infrastructure.KeeperAssignmentRepository;

/** confie un enclos à un soigneur ou le lui retire à une date donnée */
@Service
public class AssignKeeper {

    private final EnclosureRepository enclosures;
    private final KeeperAssignmentRepository assignments;

    public AssignKeeper(EnclosureRepository enclosures, KeeperAssignmentRepository assignments) {
        this.enclosures = enclosures;
        this.assignments = assignments;
    }

    @Transactional
    public KeeperAssignment assign(String keeperId, String enclosureId, LocalDate date) {
        if (!enclosures.existsById(enclosureId)) {
            throw new NoSuchElementException("enclos inconnu " + enclosureId);
        }
        if (assignments.findByKeeperIdAndEnclosureIdAndEndDateIsNull(keeperId, enclosureId).isPresent()) {
            throw new IllegalStateException(keeperId + " s'occupe déjà de l'enclos " + enclosureId);
        }
        return assignments.save(new KeeperAssignment(keeperId, enclosureId, date));
    }

    @Transactional
    public void assignToAll(String keeperId, LocalDate date) {
        enclosures.findAll().forEach(enclosure ->
                assignments.findByKeeperIdAndEnclosureIdAndEndDateIsNull(keeperId, enclosure.getId())
                        .orElseGet(() -> assignments.save(new KeeperAssignment(keeperId, enclosure.getId(), date))));
    }

    @Transactional
    public void unassign(String keeperId, String enclosureId, LocalDate date) {
        KeeperAssignment assignment = assignments.findByKeeperIdAndEnclosureIdAndEndDateIsNull(keeperId, enclosureId)
                .orElseThrow(() -> new NoSuchElementException(keeperId + " ne s'occupe pas de l'enclos " + enclosureId));
        assignment.endOn(date);
        assignments.save(assignment);
    }
}

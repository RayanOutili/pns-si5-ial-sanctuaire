package sanctuary.backend.registry.api;

import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.registry.application.AssignKeeper;
import sanctuary.backend.registry.domain.AnimalAssignment;
import sanctuary.backend.registry.domain.Enclosure;
import sanctuary.backend.registry.domain.KeeperAssignment;
import sanctuary.backend.registry.infrastructure.AnimalAssignmentRepository;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;
import sanctuary.backend.registry.infrastructure.KeeperAssignmentRepository;

/**
 * les enclos avec leurs occupants et leurs soigneurs du moment
 * pas d'authentification pour l'instant on l'ajoutera avec le module dédié
 */
@RestController
@RequestMapping("/api/registre/enclos")
class EnclosureController {

    private final EnclosureRepository enclosures;
    private final AnimalAssignmentRepository animalAssignments;
    private final KeeperAssignmentRepository keeperAssignments;
    private final AssignKeeper assignKeeper;

    EnclosureController(EnclosureRepository enclosures, AnimalAssignmentRepository animalAssignments,
                        KeeperAssignmentRepository keeperAssignments, AssignKeeper assignKeeper) {
        this.enclosures = enclosures;
        this.animalAssignments = animalAssignments;
        this.keeperAssignments = keeperAssignments;
        this.assignKeeper = assignKeeper;
    }

    @GetMapping
    List<EnclosureView> list() {
        return enclosures.findAll().stream().map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    EnclosureView create(@RequestBody NewEnclosure request) {
        if (enclosures.existsById(request.id())) {
            throw new IllegalStateException("un enclos existe déjà avec l'identifiant " + request.id());
        }
        return view(enclosures.save(new Enclosure(request.id(), request.name(), request.type(), request.capacity())));
    }

    @PostMapping("/{enclosureId}/soigneurs")
    @ResponseStatus(HttpStatus.CREATED)
    void assignKeeper(@PathVariable String enclosureId, @RequestBody KeeperRequest request) {
        assignKeeper.assign(request.keeperId(), enclosureId, request.date() == null ? LocalDate.now() : request.date());
    }

    @DeleteMapping("/{enclosureId}/soigneurs/{keeperId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unassignKeeper(@PathVariable String enclosureId, @PathVariable String keeperId,
                        @RequestParam(required = false) LocalDate date) {
        assignKeeper.unassign(keeperId, enclosureId, date == null ? LocalDate.now() : date);
    }

    private EnclosureView view(Enclosure enclosure) {
        List<String> animals = animalAssignments.findByEnclosureIdAndEndDateIsNull(enclosure.getId()).stream()
                .map(AnimalAssignment::getAnimalId).toList();
        List<String> keepers = keeperAssignments.findByEnclosureIdAndEndDateIsNull(enclosure.getId()).stream()
                .map(KeeperAssignment::getKeeperId).toList();
        return new EnclosureView(enclosure.getId(), enclosure.getName(), enclosure.getType(), enclosure.getCapacity(),
                animals, keepers);
    }

    record NewEnclosure(String id, String name, String type, int capacity) {
    }

    record KeeperRequest(String keeperId, LocalDate date) {
    }

    record EnclosureView(String id, String name, String type, int capacity, List<String> animals,
                         List<String> keepers) {
    }
}

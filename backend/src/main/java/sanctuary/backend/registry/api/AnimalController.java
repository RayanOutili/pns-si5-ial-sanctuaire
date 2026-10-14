package sanctuary.backend.registry.api;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.registry.application.RegisterAnimal;
import sanctuary.backend.registry.application.TransferAnimal;
import sanctuary.backend.registry.domain.Animal;
import sanctuary.backend.registry.domain.AnimalAssignment;
import sanctuary.backend.registry.infrastructure.AnimalAssignmentRepository;
import sanctuary.backend.registry.infrastructure.AnimalRepository;

/**
 * les fiches des animaux leur enclos actuel et l'historique de leurs transferts
 * pas d'authentification pour l'instant on l'ajoutera avec le module dédié
 */
@RestController
@RequestMapping("/api/registre/animaux")
class AnimalController {

    private final AnimalRepository animals;
    private final AnimalAssignmentRepository assignments;
    private final RegisterAnimal registerAnimal;
    private final TransferAnimal transferAnimal;

    AnimalController(AnimalRepository animals, AnimalAssignmentRepository assignments,
                     RegisterAnimal registerAnimal, TransferAnimal transferAnimal) {
        this.animals = animals;
        this.assignments = assignments;
        this.registerAnimal = registerAnimal;
        this.transferAnimal = transferAnimal;
    }

    @GetMapping
    List<AnimalView> list() {
        return animals.findAll().stream().map(this::view).toList();
    }

    @GetMapping("/{animalId}")
    AnimalView get(@PathVariable String animalId) {
        return animals.findById(animalId).map(this::view)
                .orElseThrow(() -> new NoSuchElementException("animal inconnu " + animalId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AnimalView register(@RequestBody NewAnimal request) {
        Animal animal = new Animal(request.id(), request.name(), request.species(), request.sex(),
                request.birthDate(), request.arrivalDate());
        return view(registerAnimal.handle(animal, request.enclosureId()));
    }

    @PostMapping("/{animalId}/transferts")
    @ResponseStatus(HttpStatus.CREATED)
    AnimalView transfer(@PathVariable String animalId, @RequestBody TransferRequest request) {
        transferAnimal.handle(animalId, request.enclosureId(), request.date() == null ? LocalDate.now() : request.date());
        return get(animalId);
    }

    private AnimalView view(Animal animal) {
        List<StayView> history = assignments.findByAnimalIdOrderByStartDateDesc(animal.getId()).stream()
                .map(a -> new StayView(a.getEnclosureId(), a.getStartDate(), a.getEndDate())).toList();
        String currentEnclosure = history.stream().filter(stay -> stay.until() == null)
                .map(StayView::enclosureId).findFirst().orElse(null);
        return new AnimalView(animal.getId(), animal.getName(), animal.getSpecies(), animal.getSex().name(),
                animal.getBirthDate(), animal.getArrivalDate(), currentEnclosure, history);
    }

    record NewAnimal(String id, String name, String species, Animal.Sex sex, LocalDate birthDate,
                     LocalDate arrivalDate, String enclosureId) {
    }

    record TransferRequest(String enclosureId, LocalDate date) {
    }

    record StayView(String enclosureId, LocalDate since, LocalDate until) {
    }

    record AnimalView(String id, String name, String species, String sex, LocalDate birthDate,
                      LocalDate arrivalDate, String enclosureId, List<StayView> history) {
    }
}

package sanctuary.backend.registry.application;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.registry.domain.Animal;
import sanctuary.backend.registry.domain.AnimalAssignment;
import sanctuary.backend.registry.domain.Enclosure;
import sanctuary.backend.registry.infrastructure.AnimalAssignmentRepository;
import sanctuary.backend.registry.infrastructure.AnimalRepository;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;

/**
 * place un animal dans un enclos ou le fait changer d'enclos à une date donnée
 * l'affectation précédente est fermée pour garder l'historique
 */
@Service
public class TransferAnimal {

    private final AnimalRepository animals;
    private final EnclosureRepository enclosures;
    private final AnimalAssignmentRepository assignments;

    public TransferAnimal(AnimalRepository animals, EnclosureRepository enclosures,
                          AnimalAssignmentRepository assignments) {
        this.animals = animals;
        this.enclosures = enclosures;
        this.assignments = assignments;
    }

    @Transactional
    public AnimalAssignment handle(String animalId, String enclosureId, LocalDate date) {
        Animal animal = animals.findById(animalId)
                .orElseThrow(() -> new NoSuchElementException("animal inconnu " + animalId));
        Enclosure enclosure = enclosures.findById(enclosureId)
                .orElseThrow(() -> new NoSuchElementException("enclos inconnu " + enclosureId));
        if (date.isBefore(animal.getArrivalDate())) {
            throw new IllegalArgumentException("l'animal n'était pas encore arrivé au refuge à cette date");
        }

        Optional<AnimalAssignment> current = assignments.findByAnimalIdAndEndDateIsNull(animalId);
        if (current.isPresent() && current.get().getEnclosureId().equals(enclosureId)) {
            throw new IllegalStateException("l'animal est déjà dans l'enclos " + enclosureId);
        }
        enclosure.checkRoomFor(assignments.countByEnclosureIdAndEndDateIsNull(enclosureId));

        current.ifPresent(assignment -> {
            assignment.endOn(date);
            // on écrit la fermeture avant d'ouvrir la suivante à cause de l'index unique
            assignments.saveAndFlush(assignment);
        });
        return assignments.save(new AnimalAssignment(animalId, enclosureId, date));
    }
}

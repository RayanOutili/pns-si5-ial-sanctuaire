package sanctuary.backend.registry.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.registry.domain.Animal;
import sanctuary.backend.registry.infrastructure.AnimalRepository;

/** enregistre l'arrivée d'un animal et le place dans son premier enclos d'un seul coup */
@Service
public class RegisterAnimal {

    private final AnimalRepository animals;
    private final TransferAnimal transferAnimal;

    public RegisterAnimal(AnimalRepository animals, TransferAnimal transferAnimal) {
        this.animals = animals;
        this.transferAnimal = transferAnimal;
    }

    // si l'enclos est plein la fiche n'est pas créée non plus
    @Transactional
    public Animal handle(Animal animal, String enclosureId) {
        if (animals.existsById(animal.getId())) {
            throw new IllegalStateException("un animal existe déjà avec l'identifiant " + animal.getId());
        }
        Animal saved = animals.save(animal);
        transferAnimal.handle(saved.getId(), enclosureId, saved.getArrivalDate());
        return saved;
    }
}

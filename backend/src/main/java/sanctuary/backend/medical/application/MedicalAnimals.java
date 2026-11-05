package sanctuary.backend.medical.application;

import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import sanctuary.backend.registry.application.RegistryDirectory;

/** vérifie auprès du Registre qu'un animal existe sans jamais lire ses tables */
@Service
public class MedicalAnimals {

    private final RegistryDirectory registry;

    public MedicalAnimals(RegistryDirectory registry) {
        this.registry = registry;
    }

    public void requireAnimal(String animalId) {
        if (animalId == null || animalId.isBlank()) {
            throw new IllegalArgumentException("l'animal est obligatoire");
        }
        if (!registry.subjectExists("animal", animalId)) {
            throw new NoSuchElementException("animal inconnu " + animalId);
        }
    }
}

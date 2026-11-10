package sanctuary.backend.care.application;

import java.util.HashSet;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.stereotype.Service;
import sanctuary.backend.registry.application.RegistryDirectory;

/** vérifie les animaux et les enclos auprès du Registre sans jamais lire ses tables */
@Service
public class CareAnimals {

    private final RegistryDirectory registry;

    public CareAnimals(RegistryDirectory registry) {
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

    // un animal seul ou tous ceux qui vivent aujourd'hui dans un enclos
    public Set<String> animalsOf(String animalId, String enclosureId) {
        if (animalId != null && enclosureId != null) {
            throw new IllegalArgumentException("précisez un animal ou un enclos mais pas les deux");
        }
        if (animalId != null) {
            requireAnimal(animalId);
            return Set.of(animalId);
        }
        if (enclosureId == null) {
            throw new IllegalArgumentException("précisez un animal ou un enclos");
        }
        if (!registry.subjectExists("enclosure", enclosureId)) {
            throw new NoSuchElementException("enclos inconnu " + enclosureId);
        }
        return new HashSet<>(registry.animalsIn(enclosureId));
    }
}

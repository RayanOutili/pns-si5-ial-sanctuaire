package sanctuary.backend.registry.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Set;

// Enclos du refuge : terrestre, aquatique ou volière
@Entity
@Table(schema = "registry", name = "enclosure")
public class Enclosure {

    public static final Set<String> TYPES = Set.of("terrestrial", "aquatic", "aviary");

    @Id
    private String id;

    private String name;

    private String type;

    private int capacity;

    protected Enclosure() {
        // requis par JPA
    }

    public Enclosure(String id, String name, String type, int capacity) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("un enclos a besoin d'un identifiant et d'un nom");
        }
        if (!TYPES.contains(type)) {
            throw new IllegalArgumentException("type d'enclos inconnu " + type + " parmi " + TYPES);
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("la capacité d'un enclos doit être positive");
        }
        this.id = id;
        this.name = name;
        this.type = type;
        this.capacity = capacity;
    }

    // on refuse d'accueillir un animal de plus quand l'enclos est déjà plein
    public void checkRoomFor(long currentOccupants) {
        if (currentOccupants >= capacity) {
            throw new IllegalStateException("l'enclos " + id + " est plein avec une capacité de " + capacity);
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public int getCapacity() {
        return capacity;
    }
}

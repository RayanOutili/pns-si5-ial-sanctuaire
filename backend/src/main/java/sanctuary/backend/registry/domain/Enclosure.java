package sanctuary.backend.registry.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

// Enclos du refuge : terrestre, aquatique ou volière
@Entity
@Table(schema = "registry", name = "enclosure")
public class Enclosure {

    @Id
    private String id;

    private String name;

    private String type;

    private int capacity;

    protected Enclosure() {
        // requis par JPA
    }

    public Enclosure(String id, String name, String type, int capacity) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.capacity = capacity;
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

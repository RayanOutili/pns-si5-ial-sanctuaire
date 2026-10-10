package sanctuary.backend.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Objects;

/** la fiche d'un animal du refuge */
@Entity
@Table(schema = "registry", name = "animal")
public class Animal {

    public enum Sex { FEMALE, MALE, UNKNOWN }

    @Id
    private String id;

    private String name;

    private String species;

    @Enumerated(EnumType.STRING)
    private Sex sex;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "arrival_date")
    private LocalDate arrivalDate;

    protected Animal() {
        // requis par JPA
    }

    public Animal(String id, String name, String species, Sex sex, LocalDate birthDate, LocalDate arrivalDate) {
        this.id = requireText(id, "id");
        this.name = requireText(name, "name");
        this.species = requireText(species, "species");
        this.sex = Objects.requireNonNull(sex, "sex");
        this.arrivalDate = Objects.requireNonNull(arrivalDate, "arrivalDate");
        // la date de naissance est souvent inconnue pour un animal recueilli
        if (birthDate != null && birthDate.isAfter(arrivalDate)) {
            throw new IllegalArgumentException("un animal ne peut pas arriver avant d'être né");
        }
        this.birthDate = birthDate;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " est obligatoire");
        }
        return value;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSpecies() {
        return species;
    }

    public Sex getSex() {
        return sex;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public LocalDate getArrivalDate() {
        return arrivalDate;
    }
}

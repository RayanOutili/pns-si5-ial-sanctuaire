package sanctuary.backend.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Objects;

/** un animal vit dans un enclos à partir d'une date et jusqu'à une autre s'il en est parti */
@Entity
@Table(schema = "registry", name = "animal_assignment")
public class AnimalAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "animal_id")
    private String animalId;

    @Column(name = "enclosure_id")
    private String enclosureId;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    protected AnimalAssignment() {
        // requis par JPA
    }

    public AnimalAssignment(String animalId, String enclosureId, LocalDate startDate) {
        this.animalId = Objects.requireNonNull(animalId);
        this.enclosureId = Objects.requireNonNull(enclosureId);
        this.startDate = Objects.requireNonNull(startDate);
    }

    // l'animal quitte l'enclos ce jour-là et l'affectation reste dans l'historique
    public void endOn(LocalDate date) {
        if (endDate != null) {
            throw new IllegalStateException("cette affectation est déjà terminée");
        }
        if (date.isBefore(startDate)) {
            throw new IllegalArgumentException("un animal ne peut pas partir avant d'être arrivé");
        }
        endDate = date;
    }

    public boolean isCurrent() {
        return endDate == null;
    }

    public Long getId() {
        return id;
    }

    public String getAnimalId() {
        return animalId;
    }

    public String getEnclosureId() {
        return enclosureId;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }
}

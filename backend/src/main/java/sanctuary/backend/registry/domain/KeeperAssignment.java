package sanctuary.backend.registry.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.Objects;

/** un soigneur s'occupe d'un enclos à partir d'une date et jusqu'à une autre s'il change de poste */
@Entity
@Table(schema = "registry", name = "keeper_assignment")
public class KeeperAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "keeper_id")
    private String keeperId;

    @Column(name = "enclosure_id")
    private String enclosureId;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    protected KeeperAssignment() {
        // requis par JPA
    }

    public KeeperAssignment(String keeperId, String enclosureId, LocalDate startDate) {
        this.keeperId = Objects.requireNonNull(keeperId);
        this.enclosureId = Objects.requireNonNull(enclosureId);
        this.startDate = Objects.requireNonNull(startDate);
    }

    // le soigneur ne s'occupe plus de cet enclos à partir de ce jour
    public void endOn(LocalDate date) {
        if (endDate != null) {
            throw new IllegalStateException("cette affectation est déjà terminée");
        }
        if (date.isBefore(startDate)) {
            throw new IllegalArgumentException("une affectation ne peut pas finir avant d'avoir commencé");
        }
        endDate = date;
    }

    public boolean isCurrent() {
        return endDate == null;
    }

    public Long getId() {
        return id;
    }

    public String getKeeperId() {
        return keeperId;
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

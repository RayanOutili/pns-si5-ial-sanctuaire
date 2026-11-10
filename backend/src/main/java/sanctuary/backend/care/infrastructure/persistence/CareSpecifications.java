package sanctuary.backend.care.infrastructure.persistence;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.domain.Specification;
import sanctuary.backend.care.domain.Period;

/** le filtre commun aux observations et aux repas les animaux demandés et les bornes de la période incluses */
final class CareSpecifications {

    private CareSpecifications() {

    }

    static <T> Specification<T> forAnimals(Set<String> animalIds, Period period, String dateField) {
        return (row, query, where) -> {
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(row.get("animalId").in(animalIds));
            if (period.from() != null) {
                conditions.add(where.greaterThanOrEqualTo(row.<Instant>get(dateField), period.from()));
            }
            if (period.to() != null) {
                conditions.add(where.lessThanOrEqualTo(row.<Instant>get(dateField), period.to()));
            }
            return where.and(conditions.toArray(Predicate[]::new));
        };
    }
}

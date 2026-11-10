package sanctuary.backend.care.domain;

import java.time.Instant;

/** une période de recherche dont chaque borne peut rester ouverte avec null */
public record Period(Instant from, Instant to) {

    public static final Period ALL = new Period(null, null);

    public Period {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("la période est à l'envers, le début doit précéder la fin");
        }
    }
}

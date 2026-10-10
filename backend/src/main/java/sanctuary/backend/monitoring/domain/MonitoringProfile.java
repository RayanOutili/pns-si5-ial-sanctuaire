package sanctuary.backend.monitoring.domain;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * toutes les règles qui s'appliquent à un sujet
 * on ne change une plage normale qu'en passant par lui
 */
public class MonitoringProfile {

    private final Subject subject;
    private final Map<String, NormalRange> normalRanges;

    public MonitoringProfile(Subject subject, Map<String, NormalRange> normalRanges) {
        this.subject = Objects.requireNonNull(subject, "subject");
        this.normalRanges = new HashMap<>(normalRanges);
    }

    public Subject subject() {
        return subject;
    }

    public Optional<NormalRange> normalRangeFor(String quantity) {
        return Optional.ofNullable(normalRanges.get(quantity));
    }

    // on s'en sert quand le vétérinaire règle un seuil
    public void defineNormalRange(String quantity, NormalRange range) {
        normalRanges.put(Objects.requireNonNull(quantity), Objects.requireNonNull(range));
    }

    public Map<String, NormalRange> normalRanges() {
        return Map.copyOf(normalRanges);
    }
}

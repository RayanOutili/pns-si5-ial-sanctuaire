package sanctuary.backend.monitoring.domain;

import java.util.Objects;

/** l'animal ou l'enclos auquel se rapporte une mesure */
public record Subject(String type, String id) {

    public Subject {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
    }
}

package sanctuary.backend.care.domain;

/** type de saisie par le soigneur */
public enum ObservationType {
    OBSERVATION,
    MEAL;

    public static ObservationType fromString(String value) {
        if (value == null || value.isBlank()) {
            return OBSERVATION;
        }
        String normalized = value.trim().toUpperCase();
        if (normalized.equals("REPAS") || normalized.equals("MEAL")) {
            return MEAL;
        }
        if (normalized.equals("OBSERVATION")) {
            return OBSERVATION;
        }
        try {
            return ObservationType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("type de saisie inconnu : " + value + " (valeurs attendues : OBSERVATION, MEAL, Repas)");
        }
    }
}

package sanctuary.backend.care.domain;

public enum Eaten {
    ALL,
    PARTLY,
    NOTHING;

    public static Eaten fromString(String value) {
        if (value == null || value.isBlank()) {
            return ALL;
        }
        try {
            return Eaten.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("statut de consommation inconnu : " + value + " (attendus : ALL, PARTLY, NOTHING)");
        }
    }
}

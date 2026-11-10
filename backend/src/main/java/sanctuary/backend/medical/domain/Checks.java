package sanctuary.backend.medical.domain;

/** contrôles de saisie communs aux objets du contexte avec des messages lisibles par l'équipe */
final class Checks {

    private Checks() {

    }

    static String text(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.strip();
    }

    static <T> T present(T value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}

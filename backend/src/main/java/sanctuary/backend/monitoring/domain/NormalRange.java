package sanctuary.backend.monitoring.domain;

import java.time.Duration;
import java.util.Locale;
import java.util.Objects;

/**
 * le minimum et le maximum acceptables pour une grandeur
 * avec une tolérance pour qu'une alerte ne s'ouvre et ne se ferme pas en boucle autour d'un seuil
 * et une durée minimale hors plage avant d'ouvrir une alerte
 */
public record NormalRange(double min, double max, double tolerance, Duration minDuration) {

    public NormalRange {
        if (min > max) {
            throw new IllegalArgumentException("le minimum " + min + " dépasse le maximum " + max);
        }
        if (tolerance < 0 || min + tolerance > max - tolerance) {
            throw new IllegalArgumentException("la tolérance " + tolerance + " ne laisse plus de plage normale");
        }
        Objects.requireNonNull(minDuration, "minDuration");
        if (minDuration.isNegative()) {
            throw new IllegalArgumentException("la durée minimale ne peut pas être négative");
        }
    }

    // une plage sans tolérance ni durée qui alerte dès la première mesure hors plage
    public NormalRange(double min, double max) {
        this(min, max, 0, Duration.ZERO);
    }

    public boolean contains(double value) {
        return value >= min && value <= max;
    }

    // pour fermer une alerte la valeur doit revenir franchement dans la plage
    public boolean isBackToNormal(double value) {
        return value >= min + tolerance && value <= max - tolerance;
    }

    // explique en clair pourquoi une valeur sort de la plage
    public String describeOutOfRange(double value, String unit) {
        String limit = value > max
                ? "au-dessus de " + format(max)
                : "en dessous de " + format(min);
        return format(value) + " " + unit + ", " + limit + " " + unit;
    }

    private static String format(double value) {
        return String.format(Locale.FRANCE, "%.1f", value);
    }
}

package sanctuary.backend.monitoring.domain;

import java.util.Locale;

/** le minimum et le maximum acceptables pour une grandeur */
public record NormalRange(double min, double max) {

    public NormalRange {
        if (min > max) {
            throw new IllegalArgumentException("le minimum " + min + " dépasse le maximum " + max);
        }
    }

    public boolean contains(double value) {
        return value >= min && value <= max;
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

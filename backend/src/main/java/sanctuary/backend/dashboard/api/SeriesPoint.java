package sanctuary.backend.dashboard.api;

/** Point d'une série temporelle agrégée (par exemple par jour) */
public record SeriesPoint(
        String date,
        double moyenne,
        double minimum,
        double maximum,
        int nombre,
        String unite
) {}

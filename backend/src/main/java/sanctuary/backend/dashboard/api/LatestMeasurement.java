package sanctuary.backend.dashboard.api;

/** Dernière mesure relevée pour une grandeur */
public record LatestMeasurement(
        String grandeur,
        double valeur,
        String unite,
        String date,
        String capteur
) {}

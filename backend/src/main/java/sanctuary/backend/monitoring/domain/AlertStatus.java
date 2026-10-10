package sanctuary.backend.monitoring.domain;

/** les trois étapes de la vie d'une alerte */
public enum AlertStatus {
    OPEN,
    ACKNOWLEDGED,
    RESOLVED
}

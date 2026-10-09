package sanctuary.backend.monitoring.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** une alerte dit qu'une règle n'est pas respectée et elle a son propre cycle de vie */
public class Alert {

    private final UUID id;
    private final Subject subject;
    private final String quantity;
    private final AlertKind kind;
    private final double value;
    private final String unit;
    private final String reason;
    private final Instant raisedAt;
    private AlertStatus status;
    private Instant resolvedAt;

    public Alert(UUID id, Subject subject, String quantity, AlertKind kind, double value, String unit,
                 String reason, Instant raisedAt, AlertStatus status, Instant resolvedAt) {
        this.id = Objects.requireNonNull(id);
        this.subject = Objects.requireNonNull(subject);
        this.quantity = Objects.requireNonNull(quantity);
        this.kind = Objects.requireNonNull(kind);
        this.value = value;
        this.unit = Objects.requireNonNull(unit);
        this.reason = Objects.requireNonNull(reason);
        this.raisedAt = Objects.requireNonNull(raisedAt);
        this.status = Objects.requireNonNull(status);
        this.resolvedAt = resolvedAt;
    }

    // une mesure sort de sa plage normale donc on ouvre une alerte
    public static Alert raise(Measurement measurement, NormalRange range) {
        return new Alert(UUID.randomUUID(), measurement.subject(), measurement.quantity(),
                AlertKind.OUT_OF_NORMAL_RANGE, measurement.value(), measurement.unit(),
                range.describeOutOfRange(measurement.value(), measurement.unit()),
                measurement.recordedAt(), AlertStatus.OPEN, null);
    }

    // une valeur hors de ce que le capteur sait mesurer peut être une panne ou une vraie urgence
    public static Alert onSiteCheck(Measurement measurement, String reason) {
        return new Alert(UUID.randomUUID(), measurement.subject(), measurement.quantity(),
                AlertKind.ON_SITE_CHECK, measurement.value(), measurement.unit(), reason,
                measurement.recordedAt(), AlertStatus.OPEN, null);
    }

    // quelqu'un de l'équipe s'en occupe
    public void acknowledge() {
        if (status != AlertStatus.OPEN) {
            throw new IllegalStateException("seule une alerte ouverte peut être prise en charge");
        }
        status = AlertStatus.ACKNOWLEDGED;
    }

    // le problème est réglé ou la valeur est revenue à la normale
    public void resolve(Instant at) {
        if (status == AlertStatus.RESOLVED) {
            throw new IllegalStateException("alerte déjà résolue");
        }
        status = AlertStatus.RESOLVED;
        resolvedAt = Objects.requireNonNull(at);
    }

    public boolean isActive() {
        return status != AlertStatus.RESOLVED;
    }

    public UUID id() {
        return id;
    }

    public Subject subject() {
        return subject;
    }

    public String quantity() {
        return quantity;
    }

    public AlertKind kind() {
        return kind;
    }

    public double value() {
        return value;
    }

    public String unit() {
        return unit;
    }

    public String reason() {
        return reason;
    }

    public Instant raisedAt() {
        return raisedAt;
    }

    public AlertStatus status() {
        return status;
    }

    public Instant resolvedAt() {
        return resolvedAt;
    }
}

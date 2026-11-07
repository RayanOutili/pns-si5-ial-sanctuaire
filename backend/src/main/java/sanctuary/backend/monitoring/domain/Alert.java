package sanctuary.backend.monitoring.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** une alerte dit qu'une règle n'est pas respectée et elle a son propre cycle de vie */
public class Alert {

    // grandeur conventionnelle de l'alerte de la télémétrie qui ne mesure rien
    public static final String TELEMETRY_QUANTITY = "heartbeat";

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
    private String acknowledgedBy;
    private Instant acknowledgedAt;
    // vide quand l'alerte s'est fermée toute seule au retour à la normale
    private String resolvedBy;

    public Alert(UUID id, Subject subject, String quantity, AlertKind kind, double value, String unit,
                 String reason, Instant raisedAt, AlertStatus status, Instant resolvedAt) {
        this(id, subject, quantity, kind, value, unit, reason, raisedAt, status, resolvedAt, null, null, null);
    }

    public Alert(UUID id, Subject subject, String quantity, AlertKind kind, double value, String unit,
                 String reason, Instant raisedAt, AlertStatus status, Instant resolvedAt,
                 String acknowledgedBy, Instant acknowledgedAt, String resolvedBy) {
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
        this.acknowledgedBy = acknowledgedBy;
        this.acknowledgedAt = acknowledgedAt;
        this.resolvedBy = resolvedBy;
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

    // la valeur n'a pas bougé mais le dépassement dure depuis plus longtemps que la plage ne le permet
    public static Alert raiseOverdue(Breach breach, NormalRange range) {
        return new Alert(UUID.randomUUID(), breach.subject(), breach.quantity(), AlertKind.OUT_OF_NORMAL_RANGE,
                breach.value(), breach.unit(), range.describeOutOfRange(breach.value(), breach.unit())
                + " depuis plus de " + describe(range.minDuration()), breach.since().plus(range.minDuration()),
                AlertStatus.OPEN, null);
    }

    // la télémétrie ne donne plus signe de vie donc plus aucune mesure n'arrive
    public static Alert telemetrySilent(Duration silentFor, Instant at) {
        return new Alert(UUID.randomUUID(), Subject.TELEMETRY, TELEMETRY_QUANTITY, AlertKind.TELEMETRY_SILENT,
                silentFor.toSeconds(), "s", "aucun battement de la télémétrie depuis " + describe(silentFor),
                at, AlertStatus.OPEN, null);
    }

    // un capteur n'envoie plus rien depuis bien plus longtemps que sa fréquence attendue
    public static Alert sensorSilent(String deviceId, String quantity, Duration silentFor, Duration expected,
                                     Instant at) {
        return new Alert(UUID.randomUUID(), Subject.sensor(deviceId), quantity, AlertKind.SENSOR_SILENT,
                silentFor.toSeconds(), "s", "le capteur " + deviceId + " n'a rien envoyé depuis "
                + describe(silentFor) + " alors qu'il envoie normalement toutes les " + describe(expected),
                at, AlertStatus.OPEN, null);
    }

    // quelqu'un de l'équipe s'en occupe et on garde qui et quand
    public void acknowledge(String by, Instant at) {
        if (status != AlertStatus.OPEN) {
            throw new IllegalStateException("seule une alerte ouverte peut être prise en charge");
        }
        acknowledgedBy = requireSomeone(by);
        acknowledgedAt = Objects.requireNonNull(at);
        status = AlertStatus.ACKNOWLEDGED;
    }

    // la valeur est revenue à la normale et l'alerte se ferme toute seule
    public void resolve(Instant at) {
        if (status == AlertStatus.RESOLVED) {
            throw new IllegalStateException("alerte déjà résolue");
        }
        status = AlertStatus.RESOLVED;
        resolvedAt = Objects.requireNonNull(at);
    }

    // quelqu'un a réglé le problème par exemple après être allé vérifier sur place
    public void resolveBy(String by, Instant at) {
        String someone = requireSomeone(by);
        resolve(at);
        resolvedBy = someone;
    }

    // une durée lisible par l'équipe comme 2 min 10 s
    static String describe(Duration duration) {
        long total = duration.toSeconds();
        long hours = total / 3600;
        long minutes = total % 3600 / 60;
        long seconds = total % 60;
        StringBuilder text = new StringBuilder();
        if (hours > 0) {
            text.append(hours).append(" h ");
        }
        if (minutes > 0 || hours > 0 && seconds > 0) {
            text.append(minutes).append(" min ");
        }
        if (seconds > 0 || total == 0) {
            text.append(seconds).append(" s ");
        }
        return text.toString().trim();
    }

    private static String requireSomeone(String by) {
        if (by == null || by.isBlank()) {
            throw new IllegalArgumentException("il faut dire qui s'occupe de l'alerte");
        }
        return by;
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

    public String acknowledgedBy() {
        return acknowledgedBy;
    }

    public Instant acknowledgedAt() {
        return acknowledgedAt;
    }

    public String resolvedBy() {
        return resolvedBy;
    }
}

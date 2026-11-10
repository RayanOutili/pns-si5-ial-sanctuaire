package sanctuary.backend.monitoring.domain;

import java.util.Objects;

/**
 * ce à quoi se rapporte une mesure ou une alerte
 * un animal ou un enclos pour une mesure et aussi un capteur ou un service pour une alerte de silence
 */
public record Subject(String type, String id) {

    // la télémétrie est un sujet à part car son silence ne concerne ni un animal ni un enclos
    public static final Subject TELEMETRY = new Subject("service", "telemetrie");

    public Subject {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
    }

    // un capteur qui se tait est identifié par son propre identifiant
    public static Subject sensor(String deviceId) {
        return new Subject("sensor", deviceId);
    }
}

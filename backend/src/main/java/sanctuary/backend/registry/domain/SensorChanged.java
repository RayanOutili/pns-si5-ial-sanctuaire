package sanctuary.backend.registry.domain;

/** un capteur a été installé déplacé ou retiré et son association doit être republiée */
public record SensorChanged(String deviceId) {
}

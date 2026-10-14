package sanctuary.backend.registry.application;

import sanctuary.backend.registry.domain.Sensor;

// Message publié pour chaque capteur, au format de contrats/association-capteur.schema.json
public record SensorAssociation(String deviceId, String quantity, Subject subject) {

    public record Subject(String type, String id) {
    }

    public static SensorAssociation of(Sensor sensor) {
        return new SensorAssociation(
                sensor.getDeviceId(),
                sensor.getQuantity(),
                new Subject(sensor.getSubjectType(), sensor.getSubjectId()));
    }

    public String topic() {
        return topicOf(deviceId);
    }

    public static String topicOf(String deviceId) {
        return "evenements/capteurs/" + deviceId;
    }
}

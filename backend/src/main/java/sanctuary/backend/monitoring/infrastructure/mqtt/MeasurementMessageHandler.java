package sanctuary.backend.monitoring.infrastructure.mqtt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import sanctuary.backend.monitoring.application.EvaluateMeasurement;
import sanctuary.backend.monitoring.application.RecordSensorActivity;
import sanctuary.backend.monitoring.application.ReportSuspectMeasurement;
import sanctuary.backend.monitoring.domain.Measurement;
import sanctuary.backend.monitoring.domain.Subject;

/** vérifie chaque message contre son contrat puis lance le cas d'usage qui correspond à son topic */
@Component
class MeasurementMessageHandler {

    private static final Logger log = LoggerFactory.getLogger(MeasurementMessageHandler.class);

    private final EvaluateMeasurement evaluateMeasurement;
    private final ReportSuspectMeasurement reportSuspectMeasurement;
    private final RecordSensorActivity recordSensorActivity;
    private final RejectedMessageRepository rejects;
    private final ObjectMapper json;
    private final JsonSchema contract;
    private final JsonSchema suspectContract;

    MeasurementMessageHandler(EvaluateMeasurement evaluateMeasurement,
                              ReportSuspectMeasurement reportSuspectMeasurement,
                              RecordSensorActivity recordSensorActivity, RejectedMessageRepository rejects,
                              ObjectMapper json) throws IOException {
        this.evaluateMeasurement = evaluateMeasurement;
        this.reportSuspectMeasurement = reportSuspectMeasurement;
        this.recordSensorActivity = recordSensorActivity;
        this.rejects = rejects;
        this.json = json;
        this.contract = loadContract("mesure.schema.json");
        this.suspectContract = loadContract("mesure-suspecte.schema.json");
    }

    @ServiceActivator(inputChannel = "measurementsIn")
    public void handle(@Payload String payload, @Header(MqttHeaders.RECEIVED_TOPIC) String topic) {
        boolean suspect = MeasurementInboundConfig.SUSPECTS_TOPIC.equals(topic);
        JsonNode message;
        try {
            message = json.readTree(payload);
        } catch (IOException e) {
            reject(topic, payload, "le message n'est pas du JSON");
            return;
        }

        Set<ValidationMessage> errors = (suspect ? suspectContract : contract).validate(message);
        if (!errors.isEmpty()) {
            reject(topic, payload, "contrat non respecté " + errors);
            return;
        }

        // même une mesure suspecte prouve que le capteur parle encore
        recordSensorActivity.handle(message.get("deviceId").asText());
        if (suspect) {
            reportSuspectMeasurement.handle(toMeasurement(message), message.get("reason").asText());
        } else {
            evaluateMeasurement.handle(toMeasurement(message));
        }
    }

    // on garde le message brut et la raison pour pouvoir enquêter plus tard
    private void reject(String topic, String payload, String reason) {
        log.warn("Mesure ignorée sur {} : {}", topic, reason);
        rejects.save(new RejectedMessageEntity(topic, payload, reason, Instant.now()));
    }

    private static JsonSchema loadContract(String file) throws IOException {
        try (InputStream in = MeasurementMessageHandler.class.getResourceAsStream("/contrats/" + file)) {
            return JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7).getSchema(in);
        }
    }

    static Measurement toMeasurement(JsonNode message) {
        JsonNode subject = message.get("subject");
        return new Measurement(
                new Subject(subject.get("type").asText(), subject.get("id").asText()),
                message.get("quantity").asText(),
                message.get("value").asDouble(),
                message.get("unit").asText(),
                Instant.parse(message.get("recordedAt").asText()));
    }
}

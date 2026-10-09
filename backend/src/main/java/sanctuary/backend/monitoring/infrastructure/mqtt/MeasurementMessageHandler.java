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
import org.springframework.stereotype.Component;
import sanctuary.backend.monitoring.application.EvaluateMeasurement;
import sanctuary.backend.monitoring.domain.Measurement;
import sanctuary.backend.monitoring.domain.Subject;

/** vérifie chaque message contre le contrat puis lance le cas d'usage */
@Component
class MeasurementMessageHandler {

    private static final Logger log = LoggerFactory.getLogger(MeasurementMessageHandler.class);

    private final EvaluateMeasurement evaluateMeasurement;
    private final ObjectMapper json;
    private final JsonSchema contract;

    MeasurementMessageHandler(EvaluateMeasurement evaluateMeasurement, ObjectMapper json) throws IOException {
        this.evaluateMeasurement = evaluateMeasurement;
        this.json = json;
        try (InputStream in = getClass().getResourceAsStream("/contrats/mesure.schema.json")) {
            this.contract = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7).getSchema(in);
        }
    }

    @ServiceActivator(inputChannel = "measurementsIn")
    public void handle(String payload) {
        JsonNode message;
        try {
            message = json.readTree(payload);
        } catch (IOException e) {
            log.warn("Mesure ignorée : le message n'est pas du JSON");
            return;
        }

        Set<ValidationMessage> errors = contract.validate(message);
        if (!errors.isEmpty()) {
            log.warn("Mesure ignorée, contrat non respecté : {}", errors);
            return;
        }

        evaluateMeasurement.handle(toMeasurement(message));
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

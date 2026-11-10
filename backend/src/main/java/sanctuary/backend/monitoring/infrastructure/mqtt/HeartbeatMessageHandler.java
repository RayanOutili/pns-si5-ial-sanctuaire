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
import sanctuary.backend.monitoring.application.RecordTelemetryHeartbeat;

/** vérifie chaque battement contre son contrat puis retient qu'il est arrivé */
@Component
class HeartbeatMessageHandler {

    private static final Logger log = LoggerFactory.getLogger(HeartbeatMessageHandler.class);

    private final RecordTelemetryHeartbeat recordHeartbeat;
    private final RejectedMessageRepository rejects;
    private final ObjectMapper json;
    private final JsonSchema contract;

    HeartbeatMessageHandler(RecordTelemetryHeartbeat recordHeartbeat, RejectedMessageRepository rejects,
                            ObjectMapper json) throws IOException {
        this.recordHeartbeat = recordHeartbeat;
        this.rejects = rejects;
        this.json = json;
        try (InputStream in = HeartbeatMessageHandler.class.getResourceAsStream("/contrats/telemetrie-vie.schema.json")) {
            this.contract = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7).getSchema(in);
        }
    }

    @ServiceActivator(inputChannel = "heartbeatIn")
    public void handle(@Payload String payload, @Header(MqttHeaders.RECEIVED_TOPIC) String topic) {
        JsonNode message;
        try {
            message = json.readTree(payload);
        } catch (IOException e) {
            reject(topic, payload, "le message n'est pas du JSON");
            return;
        }

        Set<ValidationMessage> errors = contract.validate(message);
        if (!errors.isEmpty()) {
            reject(topic, payload, "contrat non respecté " + errors);
            return;
        }
        recordHeartbeat.handle();
    }

    // un battement illisible ne compte pas comme signe de vie mais on le garde pour enquêter
    private void reject(String topic, String payload, String reason) {
        log.warn("Battement ignoré sur {} : {}", topic, reason);
        rejects.save(new RejectedMessageEntity(topic, payload, reason, Instant.now()));
    }
}

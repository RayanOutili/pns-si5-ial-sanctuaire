package sanctuary.backend.monitoring.infrastructure.mqtt;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** le schéma du battement partagé avec la télémétrie accepte le bon message et refuse le reste */
class HeartbeatContractTest {

    private final ObjectMapper json = new ObjectMapper();

    private JsonSchema schema() throws Exception {
        try (InputStream in = Files.newInputStream(Path.of("../contrats/telemetrie-vie.schema.json"))) {
            return JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7).getSchema(in);
        }
    }

    private JsonNode message(String text) throws Exception {
        return json.readTree(text);
    }

    @Test
    void acceptsWhatTheTelemetryPublishes() throws Exception {
        JsonNode beat = message("{\"service\":\"telemetry\",\"sentAt\":\"2026-10-18T10:00:00.000Z\"}");

        assertThat(schema().validate(beat)).isEmpty();
    }

    @Test
    void refusesAMissingOrMalformedDate() throws Exception {
        assertThat(schema().validate(message("{\"service\":\"telemetry\"}"))).isNotEmpty();
        assertThat(schema().validate(message("{\"service\":\"telemetry\",\"sentAt\":\"hier\"}"))).isNotEmpty();
    }

    @Test
    void refusesAnEmptyServiceOrAnExtraField() throws Exception {
        assertThat(schema().validate(message("{\"service\":\"\",\"sentAt\":\"2026-10-18T10:00:00Z\"}"))).isNotEmpty();
        assertThat(schema().validate(
                message("{\"service\":\"telemetry\",\"sentAt\":\"2026-10-18T10:00:00Z\",\"x\":1}"))).isNotEmpty();
    }
}

package sanctuary.backend.registry.application;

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
import sanctuary.backend.registry.domain.Sensor;

// Vérifie que le message publié respecte le contrat partagé avec la télémétrie
class SensorAssociationContractTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void associationRespectsSharedContract() throws Exception {
        JsonSchema schema;
        try (InputStream in = Files.newInputStream(Path.of("../contrats/association-capteur.schema.json"))) {
            schema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7).getSchema(in);
        }

        Sensor sensor = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres");
        JsonNode message = json.valueToTree(SensorAssociation.of(sensor));

        assertThat(schema.validate(message)).isEmpty();
    }

    @Test
    void topicIsBuiltFromDeviceId() {
        Sensor sensor = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres");

        assertThat(SensorAssociation.of(sensor).topic()).isEqualTo("evenements/capteurs/t7");
    }
}

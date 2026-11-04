package sanctuary.backend.registry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import sanctuary.backend.registry.domain.Sensor;
import sanctuary.backend.registry.infrastructure.AnimalAssignmentRepository;
import sanctuary.backend.registry.infrastructure.AnimalRepository;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;
import sanctuary.backend.registry.infrastructure.SensorRepository;

/** le Registre expose la fréquence attendue des capteurs aux autres modules */
class RegistryDirectorySensorsTest {

    private final SensorRepository sensors = mock(SensorRepository.class);
    private final RegistryDirectory directory = new RegistryDirectory(mock(EnclosureRepository.class),
            mock(AnimalRepository.class), mock(AnimalAssignmentRepository.class), sensors);

    @Test
    void exposesTheExpectedIntervalAndTheInstallationDate() {
        Sensor probe = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres", 30);
        when(sensors.findAll()).thenReturn(List.of(probe));

        assertThat(directory.sensors()).containsExactly(new SensorInfo("t7", "water_temperature", "enclosure",
                "bassin-loutres", Duration.ofSeconds(30), probe.getInstalledAt()));
    }

    @Test
    void listsTheSensorsMeasuringASubject() {
        when(sensors.findBySubjectTypeAndSubjectId("animal", "nayla"))
                .thenReturn(List.of(new Sensor("b12", "weight", "animal", "nayla")));

        assertThat(directory.sensorsOn("animal", "nayla")).containsExactly("b12");
    }
}

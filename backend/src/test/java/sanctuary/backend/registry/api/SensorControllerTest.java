package sanctuary.backend.registry.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.registry.domain.Sensor;
import sanctuary.backend.registry.infrastructure.AnimalRepository;
import sanctuary.backend.registry.infrastructure.EnclosureRepository;
import sanctuary.backend.registry.infrastructure.SensorRepository;

/** la fréquence attendue se règle par l'API des capteurs */
class SensorControllerTest {

    private final SensorRepository sensors = mock(SensorRepository.class);
    private final EnclosureRepository enclosures = mock(EnclosureRepository.class);
    private final AnimalRepository animals = mock(AnimalRepository.class);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new SensorController(sensors, enclosures, animals, event -> { }))
            .setControllerAdvice(new RegistryErrors())
            .build();

    private static final String BODY = "{\"deviceId\":\"t8\",\"quantity\":\"water_temperature\","
            + "\"subject\":{\"type\":\"enclosure\",\"id\":\"bassin-loutres\"}%s}";

    @Test
    void installsASensorWithTheDefaultFrequencyWhenNoneIsGiven() throws Exception {
        when(enclosures.existsById("bassin-loutres")).thenReturn(true);
        when(sensors.save(any(Sensor.class))).thenAnswer(call -> call.getArgument(0));

        api.perform(post("/api/registre/capteurs").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted("")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expectedIntervalSeconds").value(300))
                .andExpect(jsonPath("$.installedAt").isNotEmpty());
    }

    @Test
    void installsASensorWithTheGivenFrequency() throws Exception {
        when(enclosures.existsById("bassin-loutres")).thenReturn(true);
        when(sensors.save(any(Sensor.class))).thenAnswer(call -> call.getArgument(0));

        api.perform(post("/api/registre/capteurs").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted(",\"expectedIntervalSeconds\":30")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expectedIntervalSeconds").value(30));
    }

    @Test
    void refusesAFrequencyOfZero() throws Exception {
        when(enclosures.existsById("bassin-loutres")).thenReturn(true);

        api.perform(post("/api/registre/capteurs").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.formatted(",\"expectedIntervalSeconds\":0")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changesTheFrequencyOfAnInstalledSensor() throws Exception {
        Sensor probe = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres");
        when(sensors.findById("t7")).thenReturn(Optional.of(probe));
        when(enclosures.existsById("bassin-loutres")).thenReturn(true);
        when(sensors.save(any(Sensor.class))).thenAnswer(call -> call.getArgument(0));

        api.perform(put("/api/registre/capteurs/t7").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":\"water_temperature\",\"subject\":{\"type\":\"enclosure\","
                                + "\"id\":\"bassin-loutres\"},\"expectedIntervalSeconds\":45}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedIntervalSeconds").value(45));
    }

    @Test
    void keepsTheFrequencyWhenTheSensorIsMovedWithoutOne() throws Exception {
        Sensor probe = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres", 30);
        when(sensors.findById("t7")).thenReturn(Optional.of(probe));
        when(enclosures.existsById("bassin-loutres")).thenReturn(true);
        when(sensors.save(any(Sensor.class))).thenAnswer(call -> call.getArgument(0));

        api.perform(put("/api/registre/capteurs/t7").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":\"water_temperature\",\"subject\":{\"type\":\"enclosure\","
                                + "\"id\":\"bassin-loutres\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedIntervalSeconds").value(30));
    }

    @Test
    void listsTheFrequencyOfEverySensor() throws Exception {
        when(sensors.findAll()).thenReturn(List.of(
                new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres", 30)));

        api.perform(get("/api/registre/capteurs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].expectedIntervalSeconds").value(30));
    }
}

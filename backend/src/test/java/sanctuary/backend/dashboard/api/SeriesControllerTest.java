package sanctuary.backend.dashboard.api;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.dashboard.infrastructure.telemetry.TelemetryClient;

class SeriesControllerTest {

    private final TelemetryClient telemetryClient = mock(TelemetryClient.class);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new SeriesController(telemetryClient))
            .build();

    @Test
    void returnsAggregatedSeriesPoints() throws Exception {
        List<SeriesPoint> points = List.of(
                new SeriesPoint("2026-10-14", 9.5, 9.2, 9.8, 4, "kg"),
                new SeriesPoint("2026-10-15", 9.4, 9.1, 9.6, 3, "kg")
        );

        when(telemetryClient.fetchSeries("animal", "nayla", "weight", "2026-10-01T00:00:00Z", "2026-10-31T00:00:00Z", "jour"))
                .thenReturn(points);

        api.perform(get("/api/series")
                        .param("type", "animal")
                        .param("id", "nayla")
                        .param("grandeur", "weight")
                        .param("depuis", "2026-10-01T00:00:00Z")
                        .param("jusqua", "2026-10-31T00:00:00Z")
                        .param("pas", "jour"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].date").value("2026-10-14"))
                .andExpect(jsonPath("$[0].moyenne").value(9.5))
                .andExpect(jsonPath("$[0].unite").value("kg"));
    }

    @Test
    void returnsLatestMeasurements() throws Exception {
        List<LatestMeasurement> latest = List.of(
                new LatestMeasurement("weight", 9.5, "kg", "2026-10-14T12:00:00Z", "b12")
        );

        when(telemetryClient.fetchLatest("animal", "nayla"))
                .thenReturn(latest);

        api.perform(get("/api/series/derniere")
                        .param("type", "animal")
                        .param("id", "nayla"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].grandeur").value("weight"))
                .andExpect(jsonPath("$[0].valeur").value(9.5))
                .andExpect(jsonPath("$[0].capteur").value("b12"));
    }

    @Test
    void returnsLatestMeasurementsForEnclosure() throws Exception {
        List<LatestMeasurement> latest = List.of(
                new LatestMeasurement("water_temperature", 20.4, "°C", "2026-10-14T12:00:00Z", "t7"),
                new LatestMeasurement("door_state", 0.0, "état", "2026-10-14T12:05:00Z", "p3")
        );

        when(telemetryClient.fetchLatest("enclosure", "bassin-loutres"))
                .thenReturn(latest);

        api.perform(get("/api/series/derniere")
                        .param("type", "enclosure")
                        .param("id", "bassin-loutres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].grandeur").value("water_temperature"))
                .andExpect(jsonPath("$[0].valeur").value(20.4))
                .andExpect(jsonPath("$[1].grandeur").value("door_state"))
                .andExpect(jsonPath("$[1].valeur").value(0.0));
    }
}

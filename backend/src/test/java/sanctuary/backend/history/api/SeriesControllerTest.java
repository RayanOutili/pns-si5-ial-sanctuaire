package sanctuary.backend.history.api;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;

/** le backend relaie l'historique de la télémétrie sans le transformer */
class SeriesControllerTest {

    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer telemetry = MockRestServiceServer.bindTo(builder).build();
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new SeriesController(builder, "http://telemetrie:3000"))
            .build();

    @Test
    void relaysTheSeriesWithItsParameters() throws Exception {
        telemetry.expect(requestTo("http://telemetrie:3000/series?type=animal&id=nayla&grandeur=weight&pas=jour"))
                .andRespond(withSuccess("[{\"date\":\"2026-10-21T00:00:00.000Z\",\"moyenne\":9.34}]",
                        MediaType.APPLICATION_JSON));

        api.perform(get("/api/series").param("type", "animal").param("id", "nayla")
                        .param("grandeur", "weight").param("pas", "jour"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].moyenne").value(9.34));
        telemetry.verify();
    }

    @Test
    void relaysTheLatestMeasurements() throws Exception {
        telemetry.expect(requestTo("http://telemetrie:3000/series/derniere?type=enclosure&id=bassin-loutres"))
                .andRespond(withSuccess("[{\"grandeur\":\"water_temperature\",\"valeur\":20.8}]",
                        MediaType.APPLICATION_JSON));

        api.perform(get("/api/series/derniere").param("type", "enclosure").param("id", "bassin-loutres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].valeur").value(20.8));
    }

    @Test
    void keepsTheTelemetryRefusalAndItsMessage() throws Exception {
        telemetry.expect(requestTo("http://telemetrie:3000/series"))
                .andRespond(withBadRequest().contentType(MediaType.APPLICATION_JSON)
                        .body("{\"message\":\"paramètres manquants : type, id\"}"));

        api.perform(get("/api/series"))
                .andExpect(status().isBadRequest())
                .andExpect(content().json("{\"message\":\"paramètres manquants : type, id\"}"));
    }

    @Test
    void answers503WhenTheTelemetryIsDown() throws Exception {
        MockMvc unreachable = MockMvcBuilders
                .standaloneSetup(new SeriesController(RestClient.builder(), "http://127.0.0.1:1"))
                .build();

        unreachable.perform(get("/api/series"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.erreur").value("la télémétrie ne répond pas"));
    }
}

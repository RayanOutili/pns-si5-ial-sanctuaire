package sanctuary.backend.monitoring.api;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.monitoring.application.HandleAlert;
import sanctuary.backend.monitoring.application.ListAlerts;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.Measurement;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.registry.application.RegistryDirectory;

/** prise en charge et résolution par l'API avec un vrai cas d'usage et un dépôt simulé */
class AlertControllerTest {

    private final AlertRepository alerts = mock(AlertRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new AlertController(new ListAlerts(alerts, registry), new HandleAlert(alerts)))
            .setControllerAdvice(new MonitoringErrors())
            .build();
    private final Alert boiling = Alert.onSiteCheck(new Measurement(new Subject("enclosure", "bassin-loutres"),
            "water_temperature", 150, "°C", Instant.parse("2026-10-09T18:00:00Z")), "hors de la plage du capteur");

    private String someone(String by) {
        return "{\"by\":\"" + by + "\"}";
    }

    @Test
    void acknowledgesAnOpenAlert() throws Exception {
        when(alerts.findById(boiling.id())).thenReturn(Optional.of(boiling));

        api.perform(post("/api/alertes/" + boiling.id() + "/prise-en-charge")
                        .contentType(MediaType.APPLICATION_JSON).content(someone("camille")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"))
                .andExpect(jsonPath("$.acknowledgedBy").value("camille"));
    }

    @Test
    void answers409ForAnAlreadyResolvedAlert() throws Exception {
        boiling.resolveBy("camille", Instant.now());
        when(alerts.findById(boiling.id())).thenReturn(Optional.of(boiling));

        api.perform(post("/api/alertes/" + boiling.id() + "/prise-en-charge")
                        .contentType(MediaType.APPLICATION_JSON).content(someone("camille")))
                .andExpect(status().isConflict());
    }

    @Test
    void answers404ForAnUnknownAlert() throws Exception {
        UUID unknown = UUID.randomUUID();
        when(alerts.findById(unknown)).thenReturn(Optional.empty());

        api.perform(post("/api/alertes/" + unknown + "/resolution")
                        .contentType(MediaType.APPLICATION_JSON).content(someone("camille")))
                .andExpect(status().isNotFound());
    }

    @Test
    void answers400WithoutSomeone() throws Exception {
        when(alerts.findById(boiling.id())).thenReturn(Optional.of(boiling));

        api.perform(post("/api/alertes/" + boiling.id() + "/resolution")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void answers400ForAnUnknownStatus() throws Exception {
        api.perform(get("/api/alertes").param("statut", "PERDUE")).andExpect(status().isBadRequest());
    }

    @Test
    void answers404ForAnUnknownEnclosure() throws Exception {
        api.perform(get("/api/alertes").param("enclos", "fantome")).andExpect(status().isNotFound());
    }
}

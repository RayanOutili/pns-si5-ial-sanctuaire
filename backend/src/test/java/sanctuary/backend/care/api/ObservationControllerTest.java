package sanctuary.backend.care.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.care.application.ListObservations;
import sanctuary.backend.care.application.RecordObservation;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationType;

class ObservationControllerTest {

    private final RecordObservation recordObservation = mock(RecordObservation.class);
    private final ListObservations listObservations = mock(ListObservations.class);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new ObservationController(recordObservation, listObservations))
            .setControllerAdvice(new CareErrors())
            .build();

    @Test
    void recordsAnObservationAndReturnsCreated() throws Exception {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-10-14T12:00:00Z");
        Observation obs = new Observation(id, "nayla", "camille", ObservationType.OBSERVATION,
                "Nayla se repose au soleil", now, false);

        when(recordObservation.handle(eq("nayla"), eq("camille"), eq(ObservationType.OBSERVATION),
                eq("Nayla se repose au soleil"), eq(false))).thenReturn(obs);

        api.perform(post("/api/soins/observations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": "nayla",
                                  "keeperId": "camille",
                                  "type": "OBSERVATION",
                                  "content": "Nayla se repose au soleil",
                                  "flagged": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.animalId").value("nayla"))
                .andExpect(jsonPath("$.author").value("camille"))
                .andExpect(jsonPath("$.keeperId").value("camille"))
                .andExpect(jsonPath("$.text").value("Nayla se repose au soleil"))
                .andExpect(jsonPath("$.flagged").value(false));
    }

    @Test
    void supportsFrontendFieldNamesAuthorAndText() throws Exception {
        UUID id = UUID.randomUUID();
        Instant now = Instant.parse("2026-10-14T12:00:00Z");
        Observation obs = new Observation(id, "nayla", "camille", ObservationType.OBSERVATION,
                "Nayla nage vivement", now, true);

        when(recordObservation.handle(eq("nayla"), eq("camille"), eq(ObservationType.OBSERVATION),
                eq("Nayla nage vivement"), eq(true))).thenReturn(obs);

        api.perform(post("/api/soins/observations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": "nayla",
                                  "author": "camille",
                                  "text": "Nayla nage vivement",
                                  "flagged": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("camille"))
                .andExpect(jsonPath("$.text").value("Nayla nage vivement"))
                .andExpect(jsonPath("$.flagged").value(true));
    }

    @Test
    void defaultsKeeperIdIfNotProvided() throws Exception {
        UUID id = UUID.randomUUID();
        Observation obs = new Observation(id, "nayla", "camille", ObservationType.OBSERVATION,
                "Tout va bien", Instant.now(), false);

        when(recordObservation.handle(eq("nayla"), eq("camille"), any(), anyString(), anyBoolean()))
                .thenReturn(obs);

        api.perform(post("/api/soins/observations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": "nayla",
                                  "content": "Tout va bien"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.keeperId").value("camille"));
    }

    @Test
    void answers400WhenAnimalIdIsMissing() throws Exception {
        when(recordObservation.handle(any(), any(), any(), any(), anyBoolean()))
                .thenThrow(new IllegalArgumentException("l'identifiant de l'animal est requis"));

        api.perform(post("/api/soins/observations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content": "Note sans animal"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value("l'identifiant de l'animal est requis"));
    }

    @Test
    void listsObservationsByEnclosureOrAnimal() throws Exception {
        UUID id = UUID.randomUUID();
        Observation obs = new Observation(id, "nayla", "camille", ObservationType.OBSERVATION,
                "Repas terminé", Instant.now(), false);
        when(listObservations.list(eq("bassin-loutres"), any())).thenReturn(List.of(obs));

        api.perform(get("/api/soins/observations?enclos=bassin-loutres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].animalId").value("nayla"))
                .andExpect(jsonPath("$[0].author").value("camille"));
    }
}

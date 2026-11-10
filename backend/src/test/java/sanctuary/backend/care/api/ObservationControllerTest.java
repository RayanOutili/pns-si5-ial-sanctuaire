package sanctuary.backend.care.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.SerializationFeature;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.care.application.CareAnimals;
import sanctuary.backend.care.application.FlagObservation;
import sanctuary.backend.care.application.ListObservations;
import sanctuary.backend.care.application.RecordObservation;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationFlagged;
import sanctuary.backend.care.domain.ObservationRepository;
import sanctuary.backend.care.domain.Period;
import sanctuary.backend.registry.application.RegistryDirectory;

/** les réponses HTTP des observations avec de vrais cas d'usage et des dépôts simulés */
class ObservationControllerTest {

    private final ObservationRepository observations = mock(ObservationRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final CareAnimals animals = new CareAnimals(registry);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new ObservationController(new RecordObservation(observations, animals, events),
                    new FlagObservation(observations, events), new ListObservations(observations, animals)))
            // les dates en texte ISO comme le fait la configuration Jackson de Spring Boot
            .setMessageConverters(new MappingJackson2HttpMessageConverter(Jackson2ObjectMapperBuilder.json()
                    .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS).build()))
            .setControllerAdvice(new CareErrors())
            .build();

    private ResultActions postJson(String url, String body) throws Exception {
        return api.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void createsAnObservationAndAnswers201() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        postJson("/api/soins/observations",
                "{\"animalId\":\"nayla\",\"author\":\"camille\",\"text\":\"Nayla boite et a peu mangé\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.animalId").value("nayla"))
                .andExpect(jsonPath("$.text").value("Nayla boite et a peu mangé"))
                .andExpect(jsonPath("$.flagged").value(false));
        verify(events, never()).publishEvent(any(Object.class));
    }

    @Test
    void createsAFlaggedObservationAndPublishesTheEvent() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        postJson("/api/soins/observations",
                "{\"animalId\":\"nayla\",\"author\":\"camille\",\"text\":\"Nayla boite\",\"flagged\":true}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.flagged").value(true))
                .andExpect(jsonPath("$.flaggedBy").value("camille"));
        verify(events).publishEvent(any(ObservationFlagged.class));
    }

    @Test
    void answers404ForAnUnknownAnimal() throws Exception {
        postJson("/api/soins/observations", "{\"animalId\":\"fantome\",\"author\":\"camille\",\"text\":\"boite\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.erreur").value("animal inconnu fantome"));
    }

    @Test
    void answers400WithoutText() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        postJson("/api/soins/observations", "{\"animalId\":\"nayla\",\"author\":\"camille\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value("le texte de l'observation est obligatoire"));
    }

    @Test
    void answers400ForAMalformedBody() throws Exception {
        postJson("/api/soins/observations", "{pas du json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value(org.hamcrest.Matchers.containsString("illisible")));
    }

    @Test
    void flagsAnExistingObservation() throws Exception {
        Observation observation = Observation.write("nayla", "camille", "Nayla boite",
                Instant.now().minusSeconds(60), Instant.now());
        when(observations.findById(observation.id())).thenReturn(Optional.of(observation));

        postJson("/api/soins/observations/" + observation.id() + "/signalement", "{\"by\":\"alex\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flagged").value(true))
                .andExpect(jsonPath("$.flaggedBy").value("alex"));
        verify(events).publishEvent(any(ObservationFlagged.class));
    }

    @Test
    void answers409ForAnAlreadyFlaggedObservation() throws Exception {
        Observation observation = Observation.write("nayla", "camille", "Nayla boite",
                Instant.now().minusSeconds(60), Instant.now());
        observation.flag("camille", Instant.now());
        when(observations.findById(observation.id())).thenReturn(Optional.of(observation));

        postJson("/api/soins/observations/" + observation.id() + "/signalement", "{\"by\":\"alex\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erreur").value("l'observation est déjà signalée au vétérinaire"));
    }

    @Test
    void answers404WhenFlaggingAnUnknownObservation() throws Exception {
        UUID unknown = UUID.randomUUID();
        when(observations.findById(unknown)).thenReturn(Optional.empty());

        postJson("/api/soins/observations/" + unknown + "/signalement", "{\"by\":\"alex\"}")
                .andExpect(status().isNotFound());
    }

    @Test
    void listsByAnimalOnAPeriod() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        Observation observation = Observation.write("nayla", "camille", "Nayla boite",
                Instant.parse("2026-10-18T08:00:00Z"), Instant.parse("2026-10-18T09:00:00Z"));
        Instant from = Instant.parse("2026-10-18T00:00:00Z");
        Instant to = Instant.parse("2026-10-18T23:00:00Z");
        when(observations.findByAnimals(Set.of("nayla"), new Period(from, to))).thenReturn(List.of(observation));

        api.perform(get("/api/soins/observations").param("animal", "nayla")
                        .param("du", "2026-10-18T00:00:00Z").param("au", "2026-10-18T23:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].text").value("Nayla boite"))
                .andExpect(jsonPath("$[0].observedAt").value("2026-10-18T08:00:00Z"));
    }

    @Test
    void listsByEnclosureThroughTheRegistry() throws Exception {
        when(registry.subjectExists("enclosure", "bassin-loutres")).thenReturn(true);
        when(registry.animalsIn("bassin-loutres")).thenReturn(List.of("nayla", "oscar"));

        api.perform(get("/api/soins/observations").param("enclos", "bassin-loutres"))
                .andExpect(status().isOk());
        verify(observations).findByAnimals(Set.of("nayla", "oscar"), Period.ALL);
    }

    @Test
    void answers400WithoutAnimalNorEnclosure() throws Exception {
        api.perform(get("/api/soins/observations"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value("précisez un animal ou un enclos"));
    }

    @Test
    void answers400ForABadDate() throws Exception {
        api.perform(get("/api/soins/observations").param("animal", "nayla").param("du", "hier"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void answers404ForAnUnknownEnclosure() throws Exception {
        api.perform(get("/api/soins/observations").param("enclos", "fantome")).andExpect(status().isNotFound());
    }
}

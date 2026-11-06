package sanctuary.backend.monitoring.api;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import sanctuary.backend.monitoring.application.ConfigureProfile;
import sanctuary.backend.monitoring.domain.MonitoringProfileRepository;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.registry.application.RegistryDirectory;

/** les réponses HTTP du réglage des plages avec un vrai cas d'usage et des dépôts simulés */
class ProfileControllerTest {

    private final MonitoringProfileRepository profiles = mock(MonitoringProfileRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final MockMvc api = MockMvcBuilders
            .standaloneSetup(new ProfileController(new ConfigureProfile(profiles, registry)))
            .setControllerAdvice(new MonitoringErrors())
            .build();

    private ResultActions putRange(String subject, String body) throws Exception {
        return api.perform(put("/api/surveillance/profils/" + subject + "/plages/weight")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void definesARange() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        when(profiles.findBySubject(new Subject("animal", "nayla"))).thenReturn(Optional.empty());

        putRange("animal/nayla", "{\"min\":8,\"max\":12,\"tolerance\":0.2,\"minDurationSeconds\":3600}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ranges.weight.max").value(12));
    }

    @Test
    void answers400ForAnInvertedRange() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);

        putRange("animal/nayla", "{\"min\":12,\"max\":8,\"tolerance\":0,\"minDurationSeconds\":0}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void answers404ForAnUnknownAnimal() throws Exception {
        putRange("animal/fantome", "{\"min\":8,\"max\":12,\"tolerance\":0,\"minDurationSeconds\":0}")
                .andExpect(status().isNotFound());
    }

    @Test
    void acceptsTheSubjectTypeInCapitals() throws Exception {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        when(profiles.findBySubject(new Subject("animal", "nayla"))).thenReturn(Optional.empty());

        putRange("ANIMAL/nayla", "{\"min\":8,\"max\":12,\"tolerance\":0,\"minDurationSeconds\":0}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("animal"));
    }
}

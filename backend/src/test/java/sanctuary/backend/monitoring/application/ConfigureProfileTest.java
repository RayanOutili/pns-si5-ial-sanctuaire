package sanctuary.backend.monitoring.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sanctuary.backend.monitoring.domain.MonitoringProfile;
import sanctuary.backend.monitoring.domain.MonitoringProfileRepository;
import sanctuary.backend.monitoring.domain.NormalRange;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.registry.application.RegistryDirectory;

/** le réglage des règles d'un sujet avec des dépôts simulés et sans Spring */
class ConfigureProfileTest {

    private final Subject nayla = new Subject("animal", "nayla");
    private final MonitoringProfileRepository profiles = mock(MonitoringProfileRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final ConfigureProfile configure = new ConfigureProfile(profiles, registry);

    @BeforeEach
    void setUp() {
        when(registry.subjectExists("animal", "nayla")).thenReturn(true);
        when(profiles.findBySubject(nayla)).thenReturn(Optional.empty());
    }

    @Test
    void createsTheFirstRuleOfAnAnimal() {
        MonitoringProfile profile = configure.defineRange(nayla, "weight",
                new NormalRange(8, 12, 0.2, Duration.ofHours(1)));

        assertThat(profile.normalRangeFor("weight")).isPresent();
        verify(profiles).save(profile);
    }

    @Test
    void refusesASubjectUnknownToTheRegistry() {
        assertThatThrownBy(() -> configure.defineRange(new Subject("animal", "fantome"), "weight",
                new NormalRange(8, 12))).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void removesARule() {
        when(profiles.findBySubject(nayla)).thenReturn(Optional.of(
                new MonitoringProfile(nayla, Map.of("weight", new NormalRange(8, 12)))));

        MonitoringProfile profile = configure.removeRange(nayla, "weight");

        assertThat(profile.normalRanges()).isEmpty();
    }

    @Test
    void cannotRemoveARuleThatDoesNotExist() {
        assertThatThrownBy(() -> configure.removeRange(nayla, "weight")).isInstanceOf(NoSuchElementException.class);
    }
}

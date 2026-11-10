package sanctuary.backend.monitoring.application;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.registry.application.RegistryDirectory;

/** les alertes d'un enclos comprennent celles des animaux qui y vivent */
class ListAlertsTest {

    private final AlertRepository alerts = mock(AlertRepository.class);
    private final RegistryDirectory registry = mock(RegistryDirectory.class);
    private final ListAlerts listAlerts = new ListAlerts(alerts, registry);

    @Test
    void includesTheAnimalsLivingInTheEnclosure() {
        when(registry.subjectExists("enclosure", "bassin-loutres")).thenReturn(true);
        when(registry.animalsIn("bassin-loutres")).thenReturn(List.of("nayla", "oscar"));
        Set<AlertStatus> active = Set.of(AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED);

        listAlerts.list("bassin-loutres", active);

        verify(alerts).findMatching(Set.of(new Subject("enclosure", "bassin-loutres"),
                new Subject("animal", "nayla"), new Subject("animal", "oscar")), active);
    }

    @Test
    void includesTheSensorsOfTheEnclosureAndOfItsAnimals() {
        when(registry.subjectExists("enclosure", "bassin-loutres")).thenReturn(true);
        when(registry.animalsIn("bassin-loutres")).thenReturn(List.of("nayla"));
        when(registry.sensorsOn("enclosure", "bassin-loutres")).thenReturn(List.of("t7", "p3"));
        when(registry.sensorsOn("animal", "nayla")).thenReturn(List.of("b12"));

        listAlerts.list("bassin-loutres", Set.of());

        verify(alerts).findMatching(Set.of(new Subject("enclosure", "bassin-loutres"), new Subject("animal", "nayla"),
                new Subject("sensor", "t7"), new Subject("sensor", "p3"), new Subject("sensor", "b12")), Set.of());
    }

    @Test
    void withoutEnclosureListsEverything() {
        listAlerts.list(null, Set.of());

        verify(alerts).findMatching(Set.of(), Set.of());
    }
}

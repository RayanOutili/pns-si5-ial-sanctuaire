package sanctuary.backend.monitoring.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.Breach;
import sanctuary.backend.monitoring.domain.BreachRepository;
import sanctuary.backend.monitoring.domain.MonitoringProfile;
import sanctuary.backend.monitoring.domain.MonitoringProfileRepository;
import sanctuary.backend.monitoring.domain.NormalRange;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.support.MutableClock;

/** une porte restée ouverte finit par ouvrir une alerte sans qu'aucune mesure n'arrive */
class CheckOverdueBreachesTest {

    private static final Subject POOL = new Subject("enclosure", "bassin-loutres");
    private static final Instant OPENED = Instant.parse("2026-10-21T09:00:00Z");

    private final InMemoryBreaches breaches = new InMemoryBreaches();
    private final MonitoringProfileRepository profiles = mock(MonitoringProfileRepository.class);
    private final InMemoryAlerts alerts = new InMemoryAlerts();
    private final List<Object> published = new ArrayList<>();
    private final MutableClock clock = new MutableClock(OPENED);
    private final CheckOverdueBreaches check = new CheckOverdueBreaches(breaches, profiles, alerts, published::add,
            clock);

    private void doorMustBeClosed() {
        MonitoringProfile profile = new MonitoringProfile(POOL,
                Map.of("door_state", new NormalRange(0, 0, 0, Duration.ofMinutes(15))));
        when(profiles.findBySubject(POOL)).thenReturn(Optional.of(profile));
    }

    @Test
    void waitsWhileTheDoorHasNotBeenOpenLongEnough() {
        doorMustBeClosed();
        breaches.save(new Breach(POOL, "door_state", OPENED, 1, "état"));
        clock.advance(Duration.ofMinutes(10));

        check.run();

        assertThat(alerts.saved).isEmpty();
        assertThat(breaches.findAll()).hasSize(1);
    }

    @Test
    void raisesTheAlertOnceTheDoorStayedOpenTooLong() {
        doorMustBeClosed();
        breaches.save(new Breach(POOL, "door_state", OPENED, 1, "état"));
        clock.advance(Duration.ofMinutes(16));

        check.run();

        assertThat(alerts.saved).hasSize(1);
        Alert alert = alerts.saved.get(0);
        assertThat(alert.raisedAt()).isEqualTo(OPENED.plus(Duration.ofMinutes(15)));
        assertThat(alert.reason()).endsWith("depuis plus de 15 min");
        assertThat(breaches.findAll()).isEmpty();
        assertThat(published).singleElement().isInstanceOf(AlertRaised.class);
    }

    @Test
    void dropsABreachWhoseRangeWasRemoved() {
        when(profiles.findBySubject(POOL)).thenReturn(Optional.empty());
        breaches.save(new Breach(POOL, "door_state", OPENED, 1, "état"));
        clock.advance(Duration.ofHours(1));

        check.run();

        assertThat(alerts.saved).isEmpty();
        assertThat(breaches.findAll()).isEmpty();
    }

    private static final class InMemoryBreaches implements BreachRepository {

        private final List<Breach> all = new ArrayList<>();

        @Override
        public Optional<Breach> find(Subject subject, String quantity) {
            return all.stream().filter(b -> b.subject().equals(subject) && b.quantity().equals(quantity)).findFirst();
        }

        @Override
        public void save(Breach breach) {
            delete(breach.subject(), breach.quantity());
            all.add(breach);
        }

        @Override
        public void delete(Subject subject, String quantity) {
            all.removeIf(b -> b.subject().equals(subject) && b.quantity().equals(quantity));
        }

        @Override
        public List<Breach> findAll() {
            return List.copyOf(all);
        }
    }
}

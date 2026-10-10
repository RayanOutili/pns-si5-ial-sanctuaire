package sanctuary.backend.monitoring.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.Measurement;
import sanctuary.backend.monitoring.domain.NormalRange;
import sanctuary.backend.monitoring.domain.Subject;

/** le cas d'usage avec un dépôt en mémoire et sans Spring */
class ReportSuspectMeasurementTest {

    private final Subject otterPool = new Subject("enclosure", "bassin-loutres");
    private final Measurement boiling =
            new Measurement(otterPool, "water_temperature", 150, "°C", Instant.parse("2026-10-09T18:00:00Z"));
    private final InMemoryAlerts alerts = new InMemoryAlerts();
    private final List<Object> events = new ArrayList<>();
    private final ReportSuspectMeasurement useCase = new ReportSuspectMeasurement(alerts, events::add);

    @Test
    void opensOnSiteCheckAndAnnouncesIt() {
        useCase.handle(boiling, "hors de la plage du capteur");

        assertThat(alerts.saved).singleElement().extracting(Alert::kind).isEqualTo(AlertKind.ON_SITE_CHECK);
        assertThat(events).singleElement().isInstanceOf(AlertRaised.class);
    }

    @Test
    void doesNotDuplicateWhileNobodyHasChecked() {
        useCase.handle(boiling, "hors de la plage du capteur");
        useCase.handle(boiling, "hors de la plage du capteur");

        assertThat(alerts.saved).hasSize(1);
    }

    @Test
    void opensEvenIfAThresholdAlertIsAlreadyActive() {
        alerts.save(Alert.raise(boiling, new NormalRange(18, 23)));

        useCase.handle(boiling, "hors de la plage du capteur");

        assertThat(alerts.saved).extracting(Alert::kind)
                .containsExactly(AlertKind.OUT_OF_NORMAL_RANGE, AlertKind.ON_SITE_CHECK);
    }

    // dépôt en mémoire qui suffit pour ces règles
    private static class InMemoryAlerts implements AlertRepository {
        final List<Alert> saved = new ArrayList<>();

        @Override
        public Optional<Alert> findActive(Subject subject, String quantity, AlertKind kind) {
            return saved.stream()
                    .filter(a -> a.subject().equals(subject) && a.quantity().equals(quantity) && a.kind() == kind)
                    .filter(Alert::isActive)
                    .findFirst();
        }

        @Override
        public Optional<Alert> findById(UUID id) {
            return saved.stream().filter(a -> a.id().equals(id)).findFirst();
        }

        @Override
        public List<Alert> findMatching(Set<Subject> subjects, Set<AlertStatus> statuses) {
            return saved;
        }

        @Override
        public void save(Alert alert) {
            saved.removeIf(a -> a.id().equals(alert.id()));
            saved.add(alert);
        }
    }
}

package sanctuary.backend.monitoring.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.Breach;
import sanctuary.backend.monitoring.domain.BreachRepository;
import sanctuary.backend.monitoring.domain.MonitoringProfile;
import sanctuary.backend.monitoring.domain.MonitoringProfileRepository;
import sanctuary.backend.monitoring.domain.NormalRange;

/**
 * ouvre l'alerte d'un dépassement qui a assez duré même si aucune nouvelle mesure n'arrive
 * c'est le cas d'une porte restée ouverte puisque son capteur ne parle qu'aux changements d'état
 */
@Service
public class CheckOverdueBreaches {

    private final BreachRepository breaches;
    private final MonitoringProfileRepository profiles;
    private final AlertRepository alerts;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Autowired
    public CheckOverdueBreaches(BreachRepository breaches, MonitoringProfileRepository profiles,
                                AlertRepository alerts, ApplicationEventPublisher events) {
        this(breaches, profiles, alerts, events, Clock.systemUTC());
    }

    public CheckOverdueBreaches(BreachRepository breaches, MonitoringProfileRepository profiles,
                                AlertRepository alerts, ApplicationEventPublisher events, Clock clock) {
        this.breaches = breaches;
        this.profiles = profiles;
        this.alerts = alerts;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public void run() {
        Instant now = clock.instant();
        for (Breach breach : breaches.findAll()) {
            Optional<NormalRange> range = profiles.findBySubject(breach.subject())
                    .flatMap((MonitoringProfile profile) -> profile.normalRangeFor(breach.quantity()));
            boolean alreadyRaised = alerts.findActive(breach.subject(), breach.quantity(),
                    AlertKind.OUT_OF_NORMAL_RANGE).isPresent();
            // la plage a été retirée ou l'alerte existe déjà donc le dépassement n'a plus de raison d'être
            if (range.isEmpty() || alreadyRaised) {
                breaches.delete(breach.subject(), breach.quantity());
                continue;
            }
            if (breach.isOverdue(range.get(), now)) {
                Alert alert = Alert.raiseOverdue(breach, range.get());
                alerts.save(alert);
                breaches.delete(breach.subject(), breach.quantity());
                events.publishEvent(AlertRaised.of(alert));
            }
        }
    }
}

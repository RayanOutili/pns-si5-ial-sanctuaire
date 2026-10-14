package sanctuary.backend.monitoring.application;

import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.Breach;
import sanctuary.backend.monitoring.domain.BreachRepository;
import sanctuary.backend.monitoring.domain.Evaluation;
import sanctuary.backend.monitoring.domain.Evaluator;
import sanctuary.backend.monitoring.domain.Measurement;
import sanctuary.backend.monitoring.domain.MonitoringProfile;
import sanctuary.backend.monitoring.domain.MonitoringProfileRepository;

/** on évalue une mesure reçue de la télémétrie */
@Service
public class EvaluateMeasurement {

    private static final Logger log = LoggerFactory.getLogger(EvaluateMeasurement.class);

    private final MonitoringProfileRepository profiles;
    private final AlertRepository alerts;
    private final BreachRepository breaches;
    private final ApplicationEventPublisher events;
    private final Evaluator evaluator = new Evaluator();

    public EvaluateMeasurement(MonitoringProfileRepository profiles, AlertRepository alerts,
                               BreachRepository breaches, ApplicationEventPublisher events) {
        this.profiles = profiles;
        this.alerts = alerts;
        this.breaches = breaches;
        this.events = events;
    }

    @Transactional
    public void handle(Measurement measurement) {
        Optional<MonitoringProfile> profile = profiles.findBySubject(measurement.subject());
        if (profile.isEmpty()) {
            return;
        }

        Optional<Alert> activeAlert = alerts.findActive(measurement.subject(), measurement.quantity(),
                AlertKind.OUT_OF_NORMAL_RANGE);
        Optional<Breach> ongoingBreach = breaches.find(measurement.subject(), measurement.quantity());
        switch (evaluator.evaluate(profile.get(), measurement, activeAlert, ongoingBreach)) {
            case Evaluation.RaiseAlert(Alert alert) -> {
                alerts.save(alert);
                breaches.delete(measurement.subject(), measurement.quantity());
                // les écouteurs ne le reçoivent qu'une fois la transaction validée
                events.publishEvent(AlertRaised.of(alert));
            }
            case Evaluation.ResolveAlert(Alert alert) -> {
                alert.resolve(measurement.recordedAt());
                alerts.save(alert);
                log.info("Alerte {} résolue : retour à la normale ({} {})", alert.id(),
                        measurement.value(), measurement.unit());
            }
            case Evaluation.StartBreach(Breach breach) -> breaches.save(breach);
            case Evaluation.ClearBreach clear -> breaches.delete(measurement.subject(), measurement.quantity());
            case Evaluation.NothingToDo nothing -> {
                // mesure normale ou alerte déjà ouverte ou dépassement trop court
            }
        }
    }
}

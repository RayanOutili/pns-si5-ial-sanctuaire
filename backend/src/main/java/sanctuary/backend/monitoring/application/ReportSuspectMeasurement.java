package sanctuary.backend.monitoring.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.Measurement;

/**
 * une mesure suspecte ouvre toujours une alerte à vérifier sur place même sans profil
 * on ne sait pas si c'est le capteur qui lâche ou une vraie urgence donc quelqu'un doit y aller
 */
@Service
public class ReportSuspectMeasurement {

    private static final Logger log = LoggerFactory.getLogger(ReportSuspectMeasurement.class);

    private final AlertRepository alerts;
    private final ApplicationEventPublisher events;

    public ReportSuspectMeasurement(AlertRepository alerts, ApplicationEventPublisher events) {
        this.alerts = alerts;
        this.events = events;
    }

    @Transactional
    public void handle(Measurement measurement, String reason) {
        // une seule alerte de ce type à la fois tant que personne n'est passé vérifier
        if (alerts.findActive(measurement.subject(), measurement.quantity(), AlertKind.ON_SITE_CHECK).isPresent()) {
            log.info("Mesure suspecte déjà signalée pour {} {}", measurement.subject().type(),
                    measurement.subject().id());
            return;
        }
        Alert alert = Alert.onSiteCheck(measurement, reason);
        alerts.save(alert);
        events.publishEvent(AlertRaised.of(alert));
    }
}

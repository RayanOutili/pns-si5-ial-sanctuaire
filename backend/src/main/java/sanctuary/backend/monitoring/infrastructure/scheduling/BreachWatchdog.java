package sanctuary.backend.monitoring.infrastructure.scheduling;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sanctuary.backend.monitoring.application.CheckOverdueBreaches;

/** la tâche régulière qui transforme en alerte un dépassement resté trop longtemps sans nouvelle mesure */
@Component
public class BreachWatchdog {

    private static final Logger log = LoggerFactory.getLogger(BreachWatchdog.class);

    private final CheckOverdueBreaches overdue;

    public BreachWatchdog(CheckOverdueBreaches overdue) {
        this.overdue = overdue;
    }

    @Scheduled(fixedDelayString = "${monitoring.silence.check-delay-ms:15000}",
            initialDelayString = "${monitoring.silence.check-delay-ms:15000}")
    public void check() {
        try {
            overdue.run();
        } catch (RuntimeException e) {
            log.error("Vérification des dépassements impossible, nouvel essai à la prochaine passe : {}",
                    e.getMessage(), e);
        }
    }
}

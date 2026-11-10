package sanctuary.backend.monitoring.infrastructure.scheduling;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import sanctuary.backend.monitoring.application.CheckSensorSilence;
import sanctuary.backend.monitoring.application.CheckTelemetrySilence;

/**
 * la tâche régulière qui cherche ce qui se tait
 * une vérification qui échoue ne doit jamais empêcher l'autre ni arrêter les passes suivantes
 */
@Component
public class SilenceWatchdog {

    private static final Logger log = LoggerFactory.getLogger(SilenceWatchdog.class);

    private final CheckTelemetrySilence telemetry;
    private final CheckSensorSilence sensors;

    public SilenceWatchdog(CheckTelemetrySilence telemetry, CheckSensorSilence sensors) {
        this.telemetry = telemetry;
        this.sensors = sensors;
    }

    @Scheduled(fixedDelayString = "${monitoring.silence.check-delay-ms:15000}",
            initialDelayString = "${monitoring.silence.check-delay-ms:15000}")
    public void check() {
        attempt("télémétrie", telemetry::run);
        attempt("capteurs", sensors::run);
    }

    private void attempt(String what, Runnable check) {
        try {
            check.run();
        } catch (RuntimeException e) {
            log.error("Vérification du silence ({}) impossible, nouvel essai à la prochaine passe : {}", what,
                    e.getMessage(), e);
        }
    }
}

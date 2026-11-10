package sanctuary.backend.monitoring.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertKind;
import sanctuary.backend.monitoring.domain.AlertRaised;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.SilenceDecision;
import sanctuary.backend.monitoring.domain.SilenceEvaluator;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.monitoring.domain.TelemetryHeartbeat;

/**
 * ouvre une alerte quand la télémétrie ne donne plus de battement et la ferme quand ils reprennent
 * tant qu'aucun battement n'est arrivé on compte le silence depuis le démarrage du backend
 */
@Service
public class CheckTelemetrySilence {

    private static final Logger log = LoggerFactory.getLogger(CheckTelemetrySilence.class);

    private final TelemetryHeartbeat heartbeat;
    private final AlertRepository alerts;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final Duration allowedSilence;
    private final SilenceEvaluator evaluator;
    private final Instant startedAt;

    @Autowired
    public CheckTelemetrySilence(TelemetryHeartbeat heartbeat, AlertRepository alerts,
                                 ApplicationEventPublisher events,
                                 @Value("${monitoring.silence.telemetry-delay-seconds:90}") long delaySeconds) {
        this(heartbeat, alerts, events, Clock.systemUTC(), Duration.ofSeconds(delaySeconds));
    }

    public CheckTelemetrySilence(TelemetryHeartbeat heartbeat, AlertRepository alerts,
                                 ApplicationEventPublisher events, Clock clock, Duration allowedSilence) {
        this.heartbeat = heartbeat;
        this.alerts = alerts;
        this.events = events;
        this.clock = clock;
        this.allowedSilence = allowedSilence;
        this.evaluator = new SilenceEvaluator(clock);
        this.startedAt = clock.instant();
    }

    @Transactional
    public void run() {
        Instant lastSign = heartbeat.last().orElse(startedAt);
        Optional<Alert> active = alerts.findActive(Subject.TELEMETRY, Alert.TELEMETRY_QUANTITY,
                AlertKind.TELEMETRY_SILENT);
        switch (evaluator.decide(lastSign, allowedSilence, active.isPresent())) {
            case SilenceDecision.RaiseAlert(Duration silentFor) -> {
                Alert alert = Alert.telemetrySilent(silentFor, clock.instant());
                alerts.save(alert);
                events.publishEvent(AlertRaised.of(alert));
            }
            case SilenceDecision.ResolveAlert resolve -> {
                Alert alert = active.orElseThrow();
                alert.resolve(clock.instant());
                alerts.save(alert);
                log.info("Alerte {} résolue : la télémétrie donne de nouveau signe de vie", alert.id());
            }
            case SilenceDecision.NothingToDo nothing -> {
                // la télémétrie bat normalement ou l'alerte est déjà ouverte
            }
        }
    }
}

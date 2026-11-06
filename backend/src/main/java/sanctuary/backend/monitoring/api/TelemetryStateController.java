package sanctuary.backend.monitoring.api;

import java.time.Instant;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.monitoring.application.ViewTelemetryState;

/** l'état de la télémétrie que la chouette du front affiche */
@RestController
class TelemetryStateController {

    private final ViewTelemetryState viewTelemetryState;

    TelemetryStateController(ViewTelemetryState viewTelemetryState) {
        this.viewTelemetryState = viewTelemetryState;
    }

    @GetMapping("/api/surveillance/telemetrie")
    TelemetryStateView get() {
        ViewTelemetryState.TelemetryState state = viewTelemetryState.now();
        return new TelemetryStateView(state.lastBeat().orElse(null), state.silent());
    }

    // dernierBattement reste vide tant que le backend n'a rien reçu depuis son démarrage
    record TelemetryStateView(Instant dernierBattement, boolean silencieuse) {
    }
}

package sanctuary.backend.monitoring.api;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.monitoring.application.HandleAlert;
import sanctuary.backend.monitoring.application.ListAlerts;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertStatus;

/**
 * alertes de la plus récente à la plus ancienne
 * pas d'authentification pour l'instant on l'ajoutera avec le front
 */
@RestController
@RequestMapping("/api/alertes")
class AlertController {

    private final ListAlerts listAlerts;
    private final HandleAlert handleAlert;

    AlertController(ListAlerts listAlerts, HandleAlert handleAlert) {
        this.listAlerts = listAlerts;
        this.handleAlert = handleAlert;
    }

    // statut ACTIVE regroupe les alertes ouvertes et prises en charge
    @GetMapping
    List<AlertView> list(@RequestParam(name = "enclos", required = false) String enclosureId,
                         @RequestParam(name = "statut", required = false) String status) {
        return listAlerts.list(enclosureId, statuses(status)).stream().map(AlertView::of).toList();
    }

    private static Set<AlertStatus> statuses(String status) {
        if (status == null) {
            return Set.of();
        }
        if (status.equals("ACTIVE")) {
            return Set.of(AlertStatus.OPEN, AlertStatus.ACKNOWLEDGED);
        }
        try {
            return Set.of(AlertStatus.valueOf(status));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("statut inconnu " + status + " parmi ACTIVE OPEN ACKNOWLEDGED RESOLVED");
        }
    }

    @PostMapping("/{alertId}/prise-en-charge")
    AlertView acknowledge(@PathVariable UUID alertId, @RequestBody Someone request) {
        return AlertView.of(handleAlert.acknowledge(alertId, request.by()));
    }

    @PostMapping("/{alertId}/resolution")
    AlertView resolve(@PathVariable UUID alertId, @RequestBody Someone request) {
        return AlertView.of(handleAlert.resolve(alertId, request.by()));
    }

    record Someone(String by) {
    }

    record AlertView(UUID id, SubjectView subject, String quantity, String kind, double value, String unit,
                     String reason, String status, Instant raisedAt, String acknowledgedBy,
                     Instant acknowledgedAt, Instant resolvedAt, String resolvedBy) {

        static AlertView of(Alert alert) {
            return new AlertView(alert.id(), new SubjectView(alert.subject().type(), alert.subject().id()),
                    alert.quantity(), alert.kind().name(), alert.value(), alert.unit(), alert.reason(),
                    alert.status().name(), alert.raisedAt(), alert.acknowledgedBy(), alert.acknowledgedAt(),
                    alert.resolvedAt(), alert.resolvedBy());
        }
    }

    record SubjectView(String type, String id) {
    }
}

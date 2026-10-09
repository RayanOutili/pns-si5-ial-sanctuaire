package sanctuary.backend.monitoring.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertRepository;

/**
 * alertes de la plus récente à la plus ancienne
 * pas d'authentification pour l'instant on l'ajoutera avec le front
 */
@RestController
@RequestMapping("/api/alertes")
class AlertController {

    private final AlertRepository alerts;

    AlertController(AlertRepository alerts) {
        this.alerts = alerts;
    }

    @GetMapping
    List<AlertView> list() {
        return alerts.findAllOrderedByMostRecent().stream().map(AlertView::of).toList();
    }

    record AlertView(UUID id, SubjectView subject, String quantity, String kind, double value, String unit,
                     String reason, String status, Instant raisedAt, Instant resolvedAt) {

        static AlertView of(Alert alert) {
            return new AlertView(alert.id(), new SubjectView(alert.subject().type(), alert.subject().id()),
                    alert.quantity(), alert.kind().name(), alert.value(), alert.unit(), alert.reason(),
                    alert.status().name(), alert.raisedAt(), alert.resolvedAt());
        }
    }

    record SubjectView(String type, String id) {
    }
}

package sanctuary.backend.monitoring.application;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertRepository;

/**
 * ce que l'équipe fait d'une alerte ouverte
 * la personne viendra du jeton de connexion quand l'authentification sera en place
 */
@Service
public class HandleAlert {

    private final AlertRepository alerts;

    public HandleAlert(AlertRepository alerts) {
        this.alerts = alerts;
    }

    @Transactional
    public Alert acknowledge(UUID alertId, String by) {
        Alert alert = find(alertId);
        alert.acknowledge(by, Instant.now());
        alerts.save(alert);
        return alert;
    }

    @Transactional
    public Alert resolve(UUID alertId, String by) {
        Alert alert = find(alertId);
        alert.resolveBy(by, Instant.now());
        alerts.save(alert);
        return alert;
    }

    private Alert find(UUID alertId) {
        return alerts.findById(alertId).orElseThrow(() -> new NoSuchElementException("alerte inconnue " + alertId));
    }
}

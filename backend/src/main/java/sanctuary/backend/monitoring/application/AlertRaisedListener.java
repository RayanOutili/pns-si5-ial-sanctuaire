package sanctuary.backend.monitoring.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import sanctuary.backend.monitoring.domain.AlertRaised;

/** pour l'instant on journalise l'alerte et plus tard on la poussera au front */
@Component
public class AlertRaisedListener {

    private static final Logger log = LoggerFactory.getLogger(AlertRaisedListener.class);

    @TransactionalEventListener
    public void on(AlertRaised event) {
        log.warn("Alerte déclenchée pour {} {} : {}", event.subject().type(), event.subject().id(),
                event.reason());
    }
}

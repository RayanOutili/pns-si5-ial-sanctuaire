package sanctuary.backend.medical.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import sanctuary.backend.care.domain.ObservationFlagged;

/** écoute les soins quotidiens et laisse le dossier médical accueillir chaque observation signalée */
@Component
public class ObservationFlaggedListener {

    private static final Logger log = LoggerFactory.getLogger(ObservationFlaggedListener.class);
    private static final int MAX_ATTEMPTS = 3;

    private final AttachFlaggedObservation attach;

    public ObservationFlaggedListener(AttachFlaggedObservation attach) {
        this.attach = attach;
    }

    @TransactionalEventListener
    public void on(ObservationFlagged event) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                attach.handle(event);
                return;
            } catch (OptimisticLockingFailureException | DataIntegrityViolationException e) {
                // un vétérinaire écrivait dans le même dossier alors on réessaie sur le dossier à jour
                log.warn("Dossier de {} modifié en même temps essai {} sur {}", event.animalId(), attempt,
                        MAX_ATTEMPTS);
            } catch (RuntimeException e) {
                giveUp(event, e);
                return;
            }
        }
        giveUp(event, null);
    }

    // l'observation est déjà enregistrée côté soins et son échec ne doit pas faire échouer la requête du soigneur
    private void giveUp(ObservationFlagged event, RuntimeException cause) {
        log.error("Observation {} signalée mais absente du dossier de {}", event.observationId(),
                event.animalId(), cause);
    }
}

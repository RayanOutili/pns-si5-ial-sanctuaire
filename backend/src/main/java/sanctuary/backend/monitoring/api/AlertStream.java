package sanctuary.backend.monitoring.api;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import sanctuary.backend.monitoring.domain.AlertChanged;

/**
 * pousse chaque changement d'alerte aux écrans ouverts par des événements envoyés par le serveur
 * le front n'a rien à envoyer donc un flux à sens unique suffit et passe tel quel par Traefik
 */
@Component
public class AlertStream {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter open() {
        // pas de délai d'expiration car l'écran reste ouvert toute la journée
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));
        emitter.onError(error -> emitters.remove(emitter));
        return emitter;
    }

    // envoyé seulement une fois la transaction validée pour que le front relise des données à jour
    @TransactionalEventListener(fallbackExecution = true)
    public void on(AlertChanged change) {
        send(SseEmitter.event().name("alerte")
                .data(Map.of("id", change.alertId().toString(), "statut", change.status().name())));
    }

    // un commentaire régulier garde la connexion ouverte à travers les proxys
    @Scheduled(fixedDelay = 25_000)
    public void keepAlive() {
        send(SseEmitter.event().comment("toujours là"));
    }

    int openStreams() {
        return emitters.size();
    }

    private void send(SseEmitter.SseEventBuilder event) {
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(event);
            } catch (IOException | IllegalStateException e) {
                emitters.remove(emitter);
            }
        }
    }
}

package sanctuary.backend.monitoring.api;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** le flux des changements d'alertes que les écrans écoutent pour se mettre à jour seuls */
@RestController
class AlertStreamController {

    private final AlertStream stream;

    AlertStreamController(AlertStream stream) {
        this.stream = stream;
    }

    @GetMapping(path = "/api/alertes/flux", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter follow() {
        return stream.open();
    }
}

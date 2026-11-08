package sanctuary.backend.care.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.care.application.ListObservations;
import sanctuary.backend.care.application.RecordObservation;
import sanctuary.backend.care.domain.Observation;
import sanctuary.backend.care.domain.ObservationType;

/**
 * API REST pour la saisie et la consultation des observations des animaux.
 * Route : /api/soins/observations
 */
@RestController
@RequestMapping("/api/soins/observations")
public class ObservationController {

    private final RecordObservation recordObservation;
    private final ListObservations listObservations;

    public ObservationController(RecordObservation recordObservation, ListObservations listObservations) {
        this.recordObservation = recordObservation;
        this.listObservations = listObservations;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ObservationView record(@RequestBody NewObservation request) {
        String keeperId = request.author() != null && !request.author().isBlank()
                ? request.author().trim()
                : (request.keeperId() != null && !request.keeperId().isBlank() ? request.keeperId().trim() : "camille");

        String content = request.text() != null && !request.text().isBlank()
                ? request.text().trim()
                : request.content();

        ObservationType type = ObservationType.fromString(request.type());
        Observation saved = recordObservation.handle(
                request.animalId(),
                keeperId,
                type,
                content,
                request.flagged()
        );
        return ObservationView.of(saved);
    }

    @GetMapping
    public List<ObservationView> list(@RequestParam(name = "enclos", required = false) String enclosureId,
                                      @RequestParam(name = "animalId", required = false) String animalId) {
        return listObservations.list(enclosureId, animalId).stream()
                .map(ObservationView::of)
                .toList();
    }

    @GetMapping("/{id}")
    public ObservationView get(@PathVariable UUID id) {
        return ObservationView.of(listObservations.get(id));
    }

    public record NewObservation(
            String animalId,
            String keeperId,
            String author,
            String type,
            String content,
            String text,
            Instant observedAt,
            boolean flagged
    ) {
    }

    public record ObservationView(
            UUID id,
            String animalId,
            String author,
            String keeperId,
            String type,
            String text,
            String content,
            Instant observedAt,
            Instant recordedAt,
            boolean flagged
    ) {
        public static ObservationView of(Observation o) {
            return new ObservationView(
                    o.id(),
                    o.animalId(),
                    o.keeperId(),
                    o.keeperId(),
                    o.type().name(),
                    o.content(),
                    o.content(),
                    o.recordedAt(),
                    o.recordedAt(),
                    o.isFlagged()
            );
        }
    }
}

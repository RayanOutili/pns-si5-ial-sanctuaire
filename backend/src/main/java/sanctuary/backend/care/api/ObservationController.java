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
import sanctuary.backend.care.application.FlagObservation;
import sanctuary.backend.care.application.ListObservations;
import sanctuary.backend.care.application.RecordObservation;
import sanctuary.backend.care.domain.Observation;

/**
 * les observations des soigneurs de la plus récente à la plus ancienne
 * pas d'authentification pour l'instant on l'ajoutera avec le module dédié
 */
@RestController
@RequestMapping("/api/soins/observations")
class ObservationController {

    private final RecordObservation recordObservation;
    private final FlagObservation flagObservation;
    private final ListObservations listObservations;

    ObservationController(RecordObservation recordObservation, FlagObservation flagObservation,
                          ListObservations listObservations) {
        this.recordObservation = recordObservation;
        this.flagObservation = flagObservation;
        this.listObservations = listObservations;
    }

    // un animal ou un enclos et une période facultative du et au inclus
    @GetMapping
    List<ObservationView> list(@RequestParam(name = "animal", required = false) String animalId,
                               @RequestParam(name = "enclos", required = false) String enclosureId,
                               @RequestParam(name = "du", required = false) Instant from,
                               @RequestParam(name = "au", required = false) Instant to) {
        return listObservations.list(animalId, enclosureId, from, to).stream().map(ObservationView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ObservationView write(@RequestBody NewObservation request) {
        return ObservationView.of(recordObservation.handle(request.animalId(), request.author(), request.text(),
                request.observedAt(), request.flagged()));
    }

    @PostMapping("/{observationId}/signalement")
    ObservationView flag(@PathVariable UUID observationId, @RequestBody Someone request) {
        return ObservationView.of(flagObservation.handle(observationId, request.by()));
    }

    record NewObservation(String animalId, String author, String text, Instant observedAt, boolean flagged) {
    }

    record Someone(String by) {
    }

    record ObservationView(UUID id, String animalId, String author, String text, Instant observedAt,
                           boolean flagged, String flaggedBy, Instant flaggedAt) {

        static ObservationView of(Observation observation) {
            return new ObservationView(observation.id(), observation.animalId(), observation.author(),
                    observation.text(), observation.observedAt(), observation.isFlagged(),
                    observation.flaggedBy(), observation.flaggedAt());
        }
    }
}

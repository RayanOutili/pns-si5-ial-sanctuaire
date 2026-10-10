package sanctuary.backend.monitoring.domain;

import java.time.Instant;
import java.util.Optional;

/**
 * applique les règles d'un profil à une mesure
 * il croise le profil et l'alerte en cours donc il n'appartient à aucun des deux
 */
public class Evaluator {

    public Evaluation evaluate(MonitoringProfile profile, Measurement measurement, Optional<Alert> activeAlert,
                               Optional<Breach> ongoingBreach) {
        Optional<NormalRange> found = profile.normalRangeFor(measurement.quantity());
        if (found.isEmpty()) {
            return new Evaluation.NothingToDo();
        }
        NormalRange range = found.get();
        double value = measurement.value();

        // une alerte ouverte ne se ferme qu'au retour franc dans la plage
        if (activeAlert.isPresent()) {
            return range.isBackToNormal(value)
                    ? new Evaluation.ResolveAlert(activeAlert.get())
                    : new Evaluation.NothingToDo();
        }
        if (range.contains(value)) {
            return ongoingBreach.isPresent() ? new Evaluation.ClearBreach() : new Evaluation.NothingToDo();
        }

        // hors plage sans alerte donc on regarde depuis quand
        Instant since = ongoingBreach.map(Breach::since).orElse(measurement.recordedAt());
        if (!measurement.recordedAt().isBefore(since.plus(range.minDuration()))) {
            return new Evaluation.RaiseAlert(Alert.raise(measurement, range));
        }
        return ongoingBreach.isPresent()
                ? new Evaluation.NothingToDo()
                : new Evaluation.StartBreach(new Breach(measurement.subject(), measurement.quantity(),
                        measurement.recordedAt()));
    }
}

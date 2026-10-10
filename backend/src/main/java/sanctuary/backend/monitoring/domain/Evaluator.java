package sanctuary.backend.monitoring.domain;

import java.util.Optional;

/**
 * applique les règles d'un profil à une mesure
 * il croise le profil et l'alerte en cours donc il n'appartient à aucun des deux
 */
public class Evaluator {

    public Evaluation evaluate(MonitoringProfile profile, Measurement measurement, Optional<Alert> activeAlert) {
        Optional<NormalRange> range = profile.normalRangeFor(measurement.quantity());
        if (range.isEmpty()) {
            return new Evaluation.NothingToDo();
        }

        boolean normal = range.get().contains(measurement.value());

        // hors plage et pas encore d'alerte alors on en ouvre une seule
        if (!normal && activeAlert.isEmpty()) {
            return new Evaluation.RaiseAlert(Alert.raise(measurement, range.get()));
        }
        // retour dans la plage alors l'alerte en cours se résout toute seule
        if (normal && activeAlert.isPresent()) {
            return new Evaluation.ResolveAlert(activeAlert.get());
        }
        return new Evaluation.NothingToDo();
    }
}

package sanctuary.backend.monitoring.application;

import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.Alert;
import sanctuary.backend.monitoring.domain.AlertRepository;
import sanctuary.backend.monitoring.domain.AlertStatus;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.registry.application.RegistryDirectory;

/** les alertes à afficher par exemple celles d'un enclos de ses animaux et de leurs capteurs pour la vue soigneur */
@Service
public class ListAlerts {

    private final AlertRepository alerts;
    private final RegistryDirectory registry;

    public ListAlerts(AlertRepository alerts, RegistryDirectory registry) {
        this.alerts = alerts;
        this.registry = registry;
    }

    // sans enclos on renvoie toutes les alertes des statuts demandés
    @Transactional(readOnly = true)
    public List<Alert> list(String enclosureId, Set<AlertStatus> statuses) {
        if (enclosureId == null) {
            return alerts.findMatching(Set.of(), statuses);
        }
        if (!registry.subjectExists("enclosure", enclosureId)) {
            throw new NoSuchElementException("enclos inconnu " + enclosureId);
        }
        // l'enclos lui-même et les animaux qui y vivent aujourd'hui
        Set<Subject> subjects = new HashSet<>();
        subjects.add(new Subject("enclosure", enclosureId));
        registry.animalsIn(enclosureId).forEach(animalId -> subjects.add(new Subject("animal", animalId)));
        // et les capteurs qui les mesurent car leur silence concerne aussi ce qu'on voit sur l'enclos
        for (Subject measured : Set.copyOf(subjects)) {
            registry.sensorsOn(measured.type(), measured.id())
                    .forEach(deviceId -> subjects.add(Subject.sensor(deviceId)));
        }
        return alerts.findMatching(subjects, statuses);
    }
}

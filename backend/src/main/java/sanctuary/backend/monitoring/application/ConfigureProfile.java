package sanctuary.backend.monitoring.application;

import java.util.HashMap;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sanctuary.backend.monitoring.domain.MonitoringProfile;
import sanctuary.backend.monitoring.domain.MonitoringProfileRepository;
import sanctuary.backend.monitoring.domain.NormalRange;
import sanctuary.backend.monitoring.domain.Subject;
import sanctuary.backend.registry.application.RegistryDirectory;

/**
 * le vétérinaire règle les plages normales d'un animal ou d'un enclos
 * la restriction au seul vétérinaire viendra avec l'authentification
 */
@Service
public class ConfigureProfile {

    private final MonitoringProfileRepository profiles;
    private final RegistryDirectory registry;

    public ConfigureProfile(MonitoringProfileRepository profiles, RegistryDirectory registry) {
        this.profiles = profiles;
        this.registry = registry;
    }

    @Transactional(readOnly = true)
    public MonitoringProfile profileOf(Subject subject) {
        checkKnown(subject);
        return profiles.findBySubject(subject).orElseGet(() -> new MonitoringProfile(subject, new HashMap<>()));
    }

    // une nouvelle règle ou une règle modifiée s'applique dès la mesure suivante
    @Transactional
    public MonitoringProfile defineRange(Subject subject, String quantity, NormalRange range) {
        MonitoringProfile profile = profileOf(subject);
        profile.defineNormalRange(quantity, range);
        profiles.save(profile);
        return profile;
    }

    @Transactional
    public MonitoringProfile removeRange(Subject subject, String quantity) {
        MonitoringProfile profile = profileOf(subject);
        profile.removeNormalRange(quantity);
        profiles.save(profile);
        return profile;
    }

    private void checkKnown(Subject subject) {
        if (!registry.subjectExists(subject.type(), subject.id())) {
            throw new NoSuchElementException(subject.type() + " inconnu du Registre " + subject.id());
        }
    }
}

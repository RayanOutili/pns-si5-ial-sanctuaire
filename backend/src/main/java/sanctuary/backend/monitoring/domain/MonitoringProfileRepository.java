package sanctuary.backend.monitoring.domain;

import java.util.Optional;

/** accès aux profils de surveillance quel que soit le stockage */
public interface MonitoringProfileRepository {

    Optional<MonitoringProfile> findBySubject(Subject subject);

    void save(MonitoringProfile profile);
}

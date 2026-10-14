package sanctuary.backend.shared;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** active les tâches régulières des modules comme les nouveaux essais de publication */
@Configuration
@EnableScheduling
class SchedulingConfig {
}

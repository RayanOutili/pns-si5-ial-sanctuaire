package sanctuary.backend.monitoring.api;

import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.monitoring.application.ConfigureProfile;
import sanctuary.backend.monitoring.domain.MonitoringProfile;
import sanctuary.backend.monitoring.domain.NormalRange;
import sanctuary.backend.monitoring.domain.Subject;

/** les règles de surveillance d'un animal ou d'un enclos que le vétérinaire consulte et règle */
@RestController
@RequestMapping("/api/surveillance/profils/{type}/{id}")
class ProfileController {

    private final ConfigureProfile configureProfile;

    ProfileController(ConfigureProfile configureProfile) {
        this.configureProfile = configureProfile;
    }

    @GetMapping
    ProfileView get(@PathVariable String type, @PathVariable String id) {
        return ProfileView.of(configureProfile.profileOf(subject(type, id)));
    }

    @PutMapping("/plages/{quantity}")
    ProfileView define(@PathVariable String type, @PathVariable String id, @PathVariable String quantity,
                       @RequestBody RangeView request) {
        NormalRange range = new NormalRange(request.min(), request.max(), request.tolerance(),
                Duration.ofSeconds(request.minDurationSeconds()));
        return ProfileView.of(configureProfile.defineRange(subject(type, id), quantity, range));
    }

    @DeleteMapping("/plages/{quantity}")
    ProfileView remove(@PathVariable String type, @PathVariable String id, @PathVariable String quantity) {
        return ProfileView.of(configureProfile.removeRange(subject(type, id), quantity));
    }

    // le type arrive parfois en capitales comme ANIMAL et on le ramène au nom du domaine
    private static Subject subject(String type, String id) {
        return new Subject(type.toLowerCase(Locale.ROOT), id);
    }

    record RangeView(double min, double max, double tolerance, long minDurationSeconds) {
        static RangeView of(NormalRange range) {
            return new RangeView(range.min(), range.max(), range.tolerance(), range.minDuration().toSeconds());
        }
    }

    record ProfileView(String type, String id, Map<String, RangeView> ranges) {
        static ProfileView of(MonitoringProfile profile) {
            Map<String, RangeView> ranges = new TreeMap<>();
            profile.normalRanges().forEach((quantity, range) -> ranges.put(quantity, RangeView.of(range)));
            return new ProfileView(profile.subject().type(), profile.subject().id(), ranges);
        }
    }
}

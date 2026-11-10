package sanctuary.backend.dashboard.api;

import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import sanctuary.backend.dashboard.infrastructure.telemetry.TelemetryClient;

/**
 * Contrôleur REST relayant les séries de mesures et les dernières mesures
 * depuis la télémétrie vers le frontend (notamment les dossiers médicaux vétérinaires).
 */
@RestController
@RequestMapping("/api/series")
public class SeriesController {

    private final TelemetryClient telemetryClient;

    public SeriesController(TelemetryClient telemetryClient) {
        this.telemetryClient = telemetryClient;
    }

    @GetMapping
    public ResponseEntity<List<SeriesPoint>> getSeries(
            @RequestParam String type,
            @RequestParam String id,
            @RequestParam String grandeur,
            @RequestParam String depuis,
            @RequestParam String jusqua,
            @RequestParam(name = "pas", defaultValue = "jour") String pas
    ) {
        List<SeriesPoint> points = telemetryClient.fetchSeries(type, id, grandeur, depuis, jusqua, pas);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache().noStore().mustRevalidate())
                .body(points);
    }

    @GetMapping("/derniere")
    public ResponseEntity<List<LatestMeasurement>> getLatest(
            @RequestParam String type,
            @RequestParam String id
    ) {
        List<LatestMeasurement> latest = telemetryClient.fetchLatest(type, id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache().noStore().mustRevalidate())
                .body(latest);
    }
}

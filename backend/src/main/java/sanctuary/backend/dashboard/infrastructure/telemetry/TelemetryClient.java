package sanctuary.backend.dashboard.infrastructure.telemetry;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import sanctuary.backend.dashboard.api.LatestMeasurement;
import sanctuary.backend.dashboard.api.SeriesPoint;

/** Client HTTP vers le microservice de télémétrie pour récupérer les séries et dernières mesures */
@Component
public class TelemetryClient {

    private static final Logger log = LoggerFactory.getLogger(TelemetryClient.class);
    private final RestClient restClient;

    public TelemetryClient(@Value("${telemetry.url:http://localhost:3000}") String telemetryUrl,
                           RestClient.Builder builder) {
        this.restClient = builder.baseUrl(telemetryUrl).build();
    }

    public List<SeriesPoint> fetchSeries(String type, String id, String grandeur,
                                         String depuis, String jusqua, String pas) {
        try {
            List<SeriesPoint> result = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/series")
                            .queryParam("type", type)
                            .queryParam("id", id)
                            .queryParam("grandeur", grandeur)
                            .queryParam("depuis", depuis)
                            .queryParam("jusqua", jusqua)
                            .queryParam("pas", pas != null ? pas : "jour")
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<SeriesPoint>>() {});
            return result != null ? result : List.of();
        } catch (Exception e) {
            log.warn("Impossible de récupérer les séries auprès de la télémétrie : {}", e.getMessage());
            return List.of();
        }
    }

    public List<LatestMeasurement> fetchLatest(String type, String id) {
        try {
            List<LatestMeasurement> result = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/series/derniere")
                            .queryParam("type", type)
                            .queryParam("id", id)
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<LatestMeasurement>>() {});
            return result != null ? result : List.of();
        } catch (Exception e) {
            log.warn("Impossible de récupérer les dernières mesures auprès de la télémétrie : {}", e.getMessage());
            return List.of();
        }
    }
}

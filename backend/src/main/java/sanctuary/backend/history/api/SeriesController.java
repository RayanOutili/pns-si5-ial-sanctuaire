package sanctuary.backend.history.api;

import java.net.URI;
import java.util.Map;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

/**
 * relaie vers la télémétrie l'historique des mesures pour que le front n'ait qu'une seule porte d'entrée
 * la télémétrie reste seule propriétaire des mesures et de leurs agrégats
 */
@RestController
@RequestMapping("/api/series")
class SeriesController {

    private final RestClient telemetry;

    SeriesController(RestClient.Builder builder, @Value("${telemetry.url}") String telemetryUrl) {
        this.telemetry = builder.baseUrl(telemetryUrl).build();
    }

    @GetMapping
    ResponseEntity<String> series(@RequestParam Map<String, String> params) {
        return relay(uri -> query(uri.path("/series"), params));
    }

    @GetMapping("/derniere")
    ResponseEntity<String> latest(@RequestParam Map<String, String> params) {
        return relay(uri -> query(uri.path("/series/derniere"), params));
    }

    private static URI query(UriBuilder uri, Map<String, String> params) {
        params.forEach(uri::queryParam);
        return uri.build();
    }

    // on renvoie tel quel ce que dit la télémétrie y compris ses erreurs 400 déjà en français
    private ResponseEntity<String> relay(Function<UriBuilder, URI> uri) {
        try {
            String body = telemetry.get().uri(uri).retrieve().body(String.class);
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(body);
        } catch (RestClientResponseException e) {
            return ResponseEntity.status(e.getStatusCode()).contentType(MediaType.APPLICATION_JSON)
                    .body(e.getResponseBodyAsString());
        } catch (ResourceAccessException e) {
            return ResponseEntity.status(503).contentType(MediaType.APPLICATION_JSON)
                    .body("{\"erreur\":\"la télémétrie ne répond pas\"}");
        }
    }
}

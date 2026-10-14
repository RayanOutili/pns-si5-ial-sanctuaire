package sanctuary.backend.registry.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import sanctuary.backend.registry.domain.SensorChanged;
import sanctuary.backend.registry.infrastructure.SensorRepository;

// Publie l'association de chaque capteur en message retenu : le broker garde le dernier
// message de chaque topic, donc la télémétrie le reçoit dès qu'elle s'abonne
@Service
public class SensorAssociationPublisher {

    private static final Logger log = LoggerFactory.getLogger(SensorAssociationPublisher.class);

    private final SensorRepository sensors;
    private final MessageChannel mqttOutbound;
    private final ObjectMapper json;
    // capteurs dont l'association n'a pas encore été confirmée par le broker
    private final Set<String> pending = ConcurrentHashMap.newKeySet();

    public SensorAssociationPublisher(SensorRepository sensors, MessageChannel mqttOutbound, ObjectMapper json) {
        this.sensors = sensors;
        this.mqttOutbound = mqttOutbound;
        this.json = json;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void publishAll() {
        sensors.findAll().forEach(sensor -> pending.add(sensor.getDeviceId()));
        retryPending();
    }

    // tant que le broker n'a pas confirmé on retente régulièrement par exemple s'il était arrêté au démarrage
    @Scheduled(fixedDelayString = "${registry.associations.retry-delay-ms:10000}",
            initialDelayString = "${registry.associations.retry-delay-ms:10000}")
    public void retryPending() {
        for (String deviceId : List.copyOf(pending)) {
            if (publish(deviceId)) {
                pending.remove(deviceId);
            }
        }
    }

    // publiée après la validation de la transaction pour ne jamais annoncer un changement annulé
    @TransactionalEventListener
    public void on(SensorChanged event) {
        pending.add(event.deviceId());
        retryPending();
    }

    public Set<String> pending() {
        return Set.copyOf(pending);
    }

    private boolean publish(String deviceId) {
        return sensors.findById(deviceId)
                .map(SensorAssociation::of)
                .map(this::send)
                // un capteur retiré vide son message retenu pour que la télémétrie l'oublie
                .orElseGet(() -> clear(deviceId));
    }

    private boolean clear(String deviceId) {
        String topic = SensorAssociation.topicOf(deviceId);
        try {
            mqttOutbound.send(MessageBuilder.withPayload(new byte[0])
                    .setHeader(MqttHeaders.TOPIC, topic)
                    .setHeader(MqttHeaders.RETAINED, true)
                    .setHeader(MqttHeaders.QOS, 1)
                    .build());
            log.info("Association retirée : capteur {}", deviceId);
            return true;
        } catch (RuntimeException e) {
            log.warn("Retrait du capteur {} non publié, nouvel essai plus tard : {}", deviceId, e.getMessage());
            return false;
        }
    }

    private boolean send(SensorAssociation association) {
        try {
            mqttOutbound.send(MessageBuilder.withPayload(json.writeValueAsString(association))
                    .setHeader(MqttHeaders.TOPIC, association.topic())
                    .setHeader(MqttHeaders.RETAINED, true)
                    .setHeader(MqttHeaders.QOS, 1)
                    .build());
            log.info("Association publiée : capteur {} vers {} {}", association.deviceId(),
                    association.subject().type(), association.subject().id());
            return true;
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("association impossible à sérialiser", e);
        } catch (RuntimeException e) {
            log.warn("Association du capteur {} non publiée, nouvel essai plus tard : {}", association.deviceId(),
                    e.getMessage());
            return false;
        }
    }
}

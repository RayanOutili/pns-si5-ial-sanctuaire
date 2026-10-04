package sanctuary.backend.registry.application;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;
import sanctuary.backend.registry.infrastructure.SensorRepository;

// Publie l'association de chaque capteur en message retenu : le broker garde le dernier
// message de chaque topic, donc la télémétrie le reçoit dès qu'elle s'abonne
@Service
public class SensorAssociationPublisher {

    private static final Logger log = LoggerFactory.getLogger(SensorAssociationPublisher.class);

    private final SensorRepository sensors;
    private final MessageChannel mqttOutbound;
    private final ObjectMapper json;

    public SensorAssociationPublisher(SensorRepository sensors, MessageChannel mqttOutbound, ObjectMapper json) {
        this.sensors = sensors;
        this.mqttOutbound = mqttOutbound;
        this.json = json;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void publishAll() {
        sensors.findAll().stream().map(SensorAssociation::of).forEach(this::publish);
    }

    public void publish(SensorAssociation association) {
        try {
            mqttOutbound.send(MessageBuilder.withPayload(json.writeValueAsString(association))
                    .setHeader(MqttHeaders.TOPIC, association.topic())
                    .setHeader(MqttHeaders.RETAINED, true)
                    .setHeader(MqttHeaders.QOS, 1)
                    .build());
            log.info("Association publiée : capteur {} vers {} {}", association.deviceId(),
                    association.subject().type(), association.subject().id());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("association impossible à sérialiser", e);
        } catch (RuntimeException e) {
            log.warn("Association du capteur {} non publiée : {}", association.deviceId(), e.getMessage());
        }
    }
}

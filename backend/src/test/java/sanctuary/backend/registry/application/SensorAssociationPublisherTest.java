package sanctuary.backend.registry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessagingException;
import sanctuary.backend.registry.domain.Sensor;
import sanctuary.backend.registry.domain.SensorChanged;
import sanctuary.backend.registry.infrastructure.SensorRepository;

/** une association que le broker refuse reste en attente jusqu'au prochain essai */
class SensorAssociationPublisherTest {

    private final SensorRepository sensors = mock(SensorRepository.class);
    private final MessageChannel broker = mock(MessageChannel.class);
    private final SensorAssociationPublisher publisher =
            new SensorAssociationPublisher(sensors, broker, new ObjectMapper());

    @BeforeEach
    void setUp() {
        Sensor probe = new Sensor("t7", "water_temperature", "enclosure", "bassin-loutres");
        when(sensors.findAll()).thenReturn(List.of(probe));
        when(sensors.findById("t7")).thenReturn(Optional.of(probe));
    }

    @Test
    void publishesEveryAssociationAtStartup() {
        when(broker.send(any())).thenReturn(true);

        publisher.publishAll();

        assertThat(publisher.pending()).isEmpty();
    }

    @Test
    void keepsAnAssociationUntilTheBrokerAcceptsIt() {
        when(broker.send(any())).thenThrow(new MessagingException("broker arrêté")).thenReturn(true);

        publisher.publishAll();
        assertThat(publisher.pending()).containsExactly("t7");

        publisher.retryPending();
        assertThat(publisher.pending()).isEmpty();
        verify(broker, times(2)).send(any());
    }

    @Test
    void clearsTheRetainedMessageOfARemovedSensor() {
        when(sensors.findById("t9")).thenReturn(Optional.empty());
        when(broker.send(any())).thenReturn(true);

        publisher.on(new SensorChanged("t9"));

        verify(broker).send(argThat(message -> ((byte[]) message.getPayload()).length == 0
                && "evenements/capteurs/t9".equals(message.getHeaders().get(MqttHeaders.TOPIC))
                && Boolean.TRUE.equals(message.getHeaders().get(MqttHeaders.RETAINED))));
        assertThat(publisher.pending()).isEmpty();
    }
}

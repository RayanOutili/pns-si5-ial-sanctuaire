package sanctuary.backend.monitoring.infrastructure.mqtt;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.core.MessageProducer;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.messaging.MessageChannel;
import sanctuary.backend.shared.mqtt.MqttCredentials;

/**
 * on s'abonne au battement de la télémétrie avec une session propre et en qualité 0
 * un battement manqué n'est pas rejoué car EMQX ne garde rien pour une session non persistante
 * sinon d'anciens battements reçus d'un coup à la reconnexion cacheraient un vrai silence
 */
@Configuration
class HeartbeatInboundConfig {

    static final String HEARTBEAT_TOPIC = "evenements/telemetrie/vie";

    @Bean
    MessageChannel heartbeatIn() {
        return new DirectChannel();
    }

    @Bean
    MessageProducer heartbeatInbound(@Value("${mqtt.url}") String url, MqttCredentials credentials) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[] {url});
        options.setAutomaticReconnect(true);
        credentials.applyTo(options);
        options.setCleanSession(true);
        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        factory.setConnectionOptions(options);

        MqttPahoMessageDrivenChannelAdapter adapter = new MqttPahoMessageDrivenChannelAdapter(
                "sanctuary-backend-heartbeat", factory, HEARTBEAT_TOPIC);
        adapter.setQos(0);
        adapter.setOutputChannelName("heartbeatIn");
        return adapter;
    }
}

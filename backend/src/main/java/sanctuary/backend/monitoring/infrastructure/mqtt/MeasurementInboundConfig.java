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
 * on s'abonne à evenements/mesures avec une session persistante
 * si le backend est arrêté EMQX garde les mesures et les redonne au redémarrage
 */
@Configuration
class MeasurementInboundConfig {

    static final String MEASUREMENTS_TOPIC = "evenements/mesures";
    // valeurs hors de ce que le capteur sait mesurer qui demandent d'aller voir sur place
    static final String SUSPECTS_TOPIC = "evenements/mesures-suspectes";

    @Bean
    MessageChannel measurementsIn() {
        return new DirectChannel();
    }

    @Bean
    MessageProducer measurementsInbound(@Value("${mqtt.url}") String url, MqttCredentials credentials) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[] {url});
        options.setAutomaticReconnect(true);
        credentials.applyTo(options);
        options.setCleanSession(false);
        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        factory.setConnectionOptions(options);

        MqttPahoMessageDrivenChannelAdapter adapter = new MqttPahoMessageDrivenChannelAdapter(
                "sanctuary-backend-monitoring", factory, MEASUREMENTS_TOPIC, SUSPECTS_TOPIC);
        adapter.setQos(1, 1);
        adapter.setOutputChannelName("measurementsIn");
        return adapter;
    }
}

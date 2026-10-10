package sanctuary.backend.shared.mqtt;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;

// Connexion au broker, partagée par les modules (technique, pas un bounded context)
@Configuration
public class MqttConfig {

    @Bean
    MqttCredentials mqttCredentials(@Value("${mqtt.username}") String username,
                                    @Value("${mqtt.password}") String password) {
        return new MqttCredentials(username, password);
    }

    @Bean
    MqttPahoClientFactory mqttClientFactory(@Value("${mqtt.url}") String url, MqttCredentials credentials) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[] {url});
        options.setAutomaticReconnect(true);
        credentials.applyTo(options);
        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        factory.setConnectionOptions(options);
        return factory;
    }

    // Les modules envoient leurs messages sur ce canal, avec le topic en en-tête
    @Bean
    MessageChannel mqttOutbound() {
        return new DirectChannel();
    }

    @Bean
    @ServiceActivator(inputChannel = "mqttOutbound")
    MessageHandler mqttOutboundHandler(MqttPahoClientFactory factory) {
        MqttPahoMessageHandler handler = new MqttPahoMessageHandler("sanctuary-backend-publisher", factory);
        handler.setDefaultQos(1);
        return handler;
    }
}

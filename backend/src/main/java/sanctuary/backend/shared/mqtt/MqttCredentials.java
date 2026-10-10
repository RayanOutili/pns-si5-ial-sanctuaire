package sanctuary.backend.shared.mqtt;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;

/** identifiants du backend sur le broker partagés par ses deux connexions */
public record MqttCredentials(String username, String password) {

    // rien n'est envoyé si le compte n'est pas configuré
    public void applyTo(MqttConnectOptions options) {
        if (username == null || username.isBlank()) {
            return;
        }
        options.setUserName(username);
        options.setPassword(password == null ? new char[0] : password.toCharArray());
    }
}

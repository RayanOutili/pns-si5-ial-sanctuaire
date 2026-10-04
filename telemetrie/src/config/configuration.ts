// Toute la configuration vient des variables d'environnement, avec des valeurs
// par défaut adaptées au développement local.
export default () => ({
  port: parseInt(process.env.PORT ?? '3000', 10),
  mqtt: {
    url: process.env.MQTT_URL ?? 'mqtt://localhost:1883',
  },
});

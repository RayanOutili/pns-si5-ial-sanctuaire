// Toute la configuration vient des variables d'environnement, avec des valeurs
// par défaut adaptées au développement local.
export default () => ({
  port: parseInt(process.env.PORT ?? '3000', 10),
  mqtt: {
    url: process.env.MQTT_URL ?? 'mqtt://localhost:1883',
  },
  database: {
    host: process.env.MEASUREMENTS_DB_HOST ?? 'localhost',
    port: parseInt(process.env.MEASUREMENTS_DB_PORT ?? '5433', 10),
    name: process.env.MEASUREMENTS_DB_NAME ?? 'measurements',
    user: process.env.MEASUREMENTS_DB_USER ?? 'telemetry',
    password: process.env.MEASUREMENTS_DB_PASSWORD ?? 'telemetry',
  },
});

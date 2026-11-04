import { join } from 'path';

// une valeur absente ou invalide redonne la valeur par défaut
function positiveInt(raw: string | undefined, fallback: number): number {
  const value = parseInt(raw ?? '', 10);
  return Number.isFinite(value) && value > 0 ? value : fallback;
}

// Toute la configuration vient des variables d'environnement, avec des valeurs
// par défaut adaptées au développement local.
export default () => ({
  port: parseInt(process.env.PORT ?? '3000', 10),
  mqtt: {
    url: process.env.MQTT_URL ?? 'mqtt://localhost:1883',
    // toujours le même identifiant pour qu'EMQX retrouve notre session au redémarrage
    clientId: process.env.MQTT_CLIENT_ID ?? 'telemetry',
    // durée pendant laquelle EMQX garde la session et les mesures d'un ms arrêté
    sessionExpirySeconds: parseInt(process.env.MQTT_SESSION_EXPIRY_SECONDS ?? '86400', 10),
    // compte du ms sur le broker et vide tant que le broker accepte les connexions anonymes
    username: process.env.MQTT_USERNAME,
    password: process.env.MQTT_PASSWORD,
  },
  heartbeat: {
    // un battement de cœur toutes les 30 secondes par défaut
    intervalSeconds: positiveInt(process.env.HEARTBEAT_INTERVAL_SECONDS, 30),
  },
  database: {
    host: process.env.MEASUREMENTS_DB_HOST ?? 'localhost',
    port: parseInt(process.env.MEASUREMENTS_DB_PORT ?? '5433', 10),
    name: process.env.MEASUREMENTS_DB_NAME ?? 'measurements',
    user: process.env.MEASUREMENTS_DB_USER ?? 'telemetry',
    password: process.env.MEASUREMENTS_DB_PASSWORD ?? 'telemetry',
  },
  // Schémas des messages échangés avec le backend, à la racine du répo en local
  contractsDir: process.env.CONTRACTS_DIR ?? join(__dirname, '../../../contrats'),
});

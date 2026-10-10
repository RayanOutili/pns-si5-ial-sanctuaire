// simule le capteur de porte du bassin au format de son fabricant
// l'état part en toutes lettres et la date au format ISO
//
// utilisation
//   node porte.js --ouvrir   la porte s'ouvre
//   node porte.js --fermer   la porte se ferme
//   options --device p3  et MQTT_URL MQTT_USERNAME MQTT_PASSWORD
const mqtt = require('mqtt');

const args = process.argv.slice(2);
const option = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const brokerUrl = process.env.MQTT_URL ?? 'mqtt://localhost:1883';
const deviceId = option('--device', 'p3');
const topic = `capteurs/porte/${deviceId}`;

if (!args.includes('--ouvrir') && !args.includes('--fermer')) {
  console.error('préciser --ouvrir ou --fermer');
  process.exit(1);
}
const state = args.includes('--ouvrir') ? 'ouverte' : 'fermee';

const client = mqtt.connect(brokerUrl, {
  clientId: `simulateur-${deviceId}`,
  username: process.env.MQTT_USERNAME ?? deviceId,
  password: process.env.MQTT_PASSWORD ?? `${deviceId}-demo`,
});

// un changement d'état n'arrive qu'une fois donc il part en QoS 1 pour ne jamais se perdre
client.on('connect', async () => {
  await client.publishAsync(topic, JSON.stringify({ id: deviceId, etat: state, horodatage: new Date().toISOString() }), {
    qos: 1,
  });
  console.log(`${topic} : porte ${state} envoyé`);
  client.end();
});

client.on('error', (error) => {
  console.error(`Erreur MQTT : ${error.message}`);
  process.exitCode = 1;
});

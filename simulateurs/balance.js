// simule la balance de la mangeoire de Nayla au format de son fabricant
// le poids part en grammes sous la clé w et la date en secondes sous la clé ts
//
// utilisation
//   node balance.js               une pesée toutes les 10 s autour de 9 kg et demi
//   node balance.js --poids 7.4   une seule pesée au choix en kg
//   options --device b12  --interval 10  et MQTT_URL MQTT_USERNAME MQTT_PASSWORD
const mqtt = require('mqtt');

const args = process.argv.slice(2);
const option = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const brokerUrl = process.env.MQTT_URL ?? 'mqtt://localhost:1883';
const deviceId = option('--device', 'b12');
const intervalSeconds = Number(option('--interval', '10'));
const topic = `capteurs/balance/${deviceId}`;

const rawMessage = (kilograms) =>
  JSON.stringify({ dev: deviceId, w: Math.round(kilograms * 1000), u: 'g', ts: Math.floor(Date.now() / 1000) });

// une loutre d'Europe adulte pèse entre 7 et 12 kg
const normalWeight = () => 9 + Math.random();

const client = mqtt.connect(brokerUrl, {
  clientId: `simulateur-${deviceId}`,
  username: process.env.MQTT_USERNAME ?? deviceId,
  password: process.env.MQTT_PASSWORD ?? `${deviceId}-demo`,
});

// une pesée est rare donc elle part en QoS 1 pour ne jamais se perdre
async function sendOnce(kilograms) {
  await client.publishAsync(topic, rawMessage(kilograms), { qos: 1 });
  console.log(`${topic} : ${kilograms.toFixed(2)} kg envoyé`);
}

client.on('connect', async () => {
  if (args.includes('--poids')) {
    await sendOnce(Number(option('--poids', '9.5')));
    return client.end();
  }
  console.log(`Balance ${deviceId} connectée à ${brokerUrl}, une pesée toutes les ${intervalSeconds} s`);
  await sendOnce(normalWeight());
  setInterval(() => sendOnce(normalWeight()), intervalSeconds * 1000);
});

client.on('error', (error) => {
  console.error(`Erreur MQTT : ${error.message}`);
  process.exitCode = 1;
});

// simule le lecteur de l'abri qui lit la puce thermique implantée chez Nayla
// la température part en dixièmes de degré sous la clé dC et la date en secondes sous la clé ts
//
// utilisation
//   node puce-thermique.js              une lecture toutes les 15 s autour de 38,5 °C
//   node puce-thermique.js --temp 40.4  une seule lecture au choix en °C
//   options --device c21  --interval 15  et MQTT_URL MQTT_USERNAME MQTT_PASSWORD
const mqtt = require('mqtt');

const args = process.argv.slice(2);
const option = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const brokerUrl = process.env.MQTT_URL ?? 'mqtt://localhost:1883';
const deviceId = option('--device', 'c21');
const intervalSeconds = Number(option('--interval', '15'));
const topic = `capteurs/puce-thermique/${deviceId}`;

const client = mqtt.connect(brokerUrl, {
  clientId: `simulateur-${deviceId}`,
  username: process.env.MQTT_USERNAME ?? deviceId,
  password: process.env.MQTT_PASSWORD ?? `${deviceId}-demo`,
});

async function sendOnce(celsius) {
  const message = { chip: deviceId, dC: Math.round(celsius * 10), ts: Math.floor(Date.now() / 1000) };
  await client.publishAsync(topic, JSON.stringify(message), { qos: 1 });
  console.log(`${topic} : ${celsius.toFixed(1)} °C envoyé`);
}

client.on('connect', async () => {
  if (args.includes('--temp')) {
    await sendOnce(Number(option('--temp', '38.5')));
    return client.end();
  }
  console.log(`Lecteur de la puce ${deviceId} connecté à ${brokerUrl}, une lecture toutes les ${intervalSeconds} s`);
  const send = () => sendOnce(38.2 + Math.random() * 0.8);
  await send();
  setInterval(send, intervalSeconds * 1000);
});

client.on('error', (error) => {
  console.error(`Erreur MQTT : ${error.message}`);
  process.exitCode = 1;
});

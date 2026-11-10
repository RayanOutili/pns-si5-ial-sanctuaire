// simule la passerelle Bluetooth du bassin qui dit si elle capte la balise d'une loutre
// le constat part avec l'identifiant de la balise sous la clé beacon et la date ISO sous la clé at
//
// utilisation
//   node balise.js                  la balise bl2 d'Oscar est captée toutes les 20 s
//   node balise.js --absent         la balise n'est plus captée toutes les 20 s
//   node balise.js --une --absent   un seul constat
//   options --device bl2  --interval 20  et MQTT_URL MQTT_USERNAME MQTT_PASSWORD
const mqtt = require('mqtt');

const args = process.argv.slice(2);
const option = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const brokerUrl = process.env.MQTT_URL ?? 'mqtt://localhost:1883';
const deviceId = option('--device', 'bl2');
const intervalSeconds = Number(option('--interval', '20'));
const absent = args.includes('--absent');
const topic = `capteurs/balise/${deviceId}`;

const client = mqtt.connect(brokerUrl, {
  clientId: `simulateur-${deviceId}`,
  username: process.env.MQTT_USERNAME ?? deviceId,
  password: process.env.MQTT_PASSWORD ?? `${deviceId}-demo`,
});

async function sendOnce() {
  const message = absent
    ? { beacon: deviceId, inRange: false, at: new Date().toISOString() }
    : { beacon: deviceId, inRange: true, rssi: -60 - Math.round(Math.random() * 25), at: new Date().toISOString() };
  await client.publishAsync(topic, JSON.stringify(message), { qos: 0 });
  console.log(`${topic} : balise ${absent ? 'absente' : 'captée'}`);
}

client.on('connect', async () => {
  if (args.includes('--une')) {
    await sendOnce();
    return client.end();
  }
  console.log(`Passerelle de la balise ${deviceId} connectée à ${brokerUrl}, un constat toutes les ${intervalSeconds} s`);
  await sendOnce();
  setInterval(sendOnce, intervalSeconds * 1000);
});

client.on('error', (error) => {
  console.error(`Erreur MQTT : ${error.message}`);
  process.exitCode = 1;
});

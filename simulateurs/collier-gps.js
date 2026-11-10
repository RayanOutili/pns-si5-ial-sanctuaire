// simule le collier GPS d'Oscar qui se promène autour du bassin
// la position part en degrés décimaux avec le nombre de satellites et la date ISO
//
// utilisation
//   node collier-gps.js              un point toutes les 30 s à quelques mètres du bassin
//   node collier-gps.js --sans-fix   un seul point pris avec 2 satellites que la télémétrie rejette
//   options --device g8  --interval 30  et MQTT_URL MQTT_USERNAME MQTT_PASSWORD
const mqtt = require('mqtt');

const args = process.argv.slice(2);
const option = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const brokerUrl = process.env.MQTT_URL ?? 'mqtt://localhost:1883';
const deviceId = option('--device', 'g8');
const intervalSeconds = Number(option('--interval', '30'));
const topic = `capteurs/collier-gps/${deviceId}`;

// centre du bassin des loutres
const POOL = { lat: 43.61562, lon: 7.07193 };
// un degré de latitude fait environ 111 km donc 0,0001° fait une dizaine de mètres
let position = { ...POOL };

const client = mqtt.connect(brokerUrl, {
  clientId: `simulateur-${deviceId}`,
  username: process.env.MQTT_USERNAME ?? deviceId,
  password: process.env.MQTT_PASSWORD ?? `${deviceId}-demo`,
});

async function sendOnce(satellites) {
  const message = {
    dev: deviceId,
    lat: Math.round(position.lat * 1e6) / 1e6,
    lon: Math.round(position.lon * 1e6) / 1e6,
    sat: satellites,
    utc: new Date().toISOString(),
  };
  await client.publishAsync(topic, JSON.stringify(message), { qos: 0 });
  console.log(`${topic} : ${message.lat}, ${message.lon} avec ${satellites} satellites`);
}

// petits pas au hasard qui ramènent toujours vers le bassin
function walk() {
  position = {
    lat: position.lat + (Math.random() - 0.5) * 0.0001 + (POOL.lat - position.lat) * 0.3,
    lon: position.lon + (Math.random() - 0.5) * 0.0001 + (POOL.lon - position.lon) * 0.3,
  };
}

client.on('connect', async () => {
  if (args.includes('--sans-fix')) {
    await sendOnce(2);
    return client.end();
  }
  console.log(`Collier ${deviceId} connecté à ${brokerUrl}, un point toutes les ${intervalSeconds} s`);
  await sendOnce(7);
  setInterval(() => {
    walk();
    sendOnce(5 + Math.round(Math.random() * 5));
  }, intervalSeconds * 1000);
});

client.on('error', (error) => {
  console.error(`Erreur MQTT : ${error.message}`);
  process.exitCode = 1;
});

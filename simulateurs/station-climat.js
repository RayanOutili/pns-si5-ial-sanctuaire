// simule la station climat de l'abri des loutres au format de son fabricant
// un relevé porte la température de l'air en °C et l'humidité en % avec une date ISO
//
// utilisation
//   node station-climat.js                  un relevé toutes les 10 s autour de 15 °C et 70 %
//   node station-climat.js --temp 31        un seul relevé avec cette température
//   node station-climat.js --hum 92         un seul relevé avec cette humidité
//   options --device h5  --interval 10  et MQTT_URL MQTT_USERNAME MQTT_PASSWORD
const mqtt = require('mqtt');

const args = process.argv.slice(2);
const option = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const brokerUrl = process.env.MQTT_URL ?? 'mqtt://localhost:1883';
const deviceId = option('--device', 'h5');
const intervalSeconds = Number(option('--interval', '10'));
const topic = `capteurs/station-climat/${deviceId}`;

// un peu de bruit autour d'une valeur pour ne pas envoyer toujours la même chose
const around = (value, spread) => Math.round((value + (Math.random() - 0.5) * spread) * 10) / 10;

const client = mqtt.connect(brokerUrl, {
  clientId: `simulateur-${deviceId}`,
  username: process.env.MQTT_USERNAME ?? deviceId,
  password: process.env.MQTT_PASSWORD ?? `${deviceId}-demo`,
});

async function sendOnce(temp, hum) {
  const message = { sn: deviceId, temp, hum, time: new Date().toISOString() };
  await client.publishAsync(topic, JSON.stringify(message), { qos: 0 });
  console.log(`${topic} : ${temp} °C et ${hum} % envoyés`);
}

client.on('connect', async () => {
  if (args.includes('--temp') || args.includes('--hum')) {
    await sendOnce(Number(option('--temp', '15')), Number(option('--hum', '70')));
    return client.end();
  }
  console.log(`Station ${deviceId} connectée à ${brokerUrl}, un relevé toutes les ${intervalSeconds} s`);
  const send = () => sendOnce(around(15, 2), around(70, 6));
  await send();
  setInterval(send, intervalSeconds * 1000);
});

client.on('error', (error) => {
  console.error(`Erreur MQTT : ${error.message}`);
  process.exitCode = 1;
});

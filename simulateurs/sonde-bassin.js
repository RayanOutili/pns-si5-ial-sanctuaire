// Simule une sonde de température de bassin, avec le format du fabricant :
// {"dev":"t7","v":2480,"u":"cC","ts":1759528800}  (v en centièmes de degré)
//
// Utilisation :
//   node sonde-bassin.js              valeurs normales toutes les 5 s
//   node sonde-bassin.js --pic        une seule valeur trop chaude (24,8 °C)
//   node sonde-bassin.js --absurde    une seule valeur hors de ce que mesure la sonde (150 °C)
//   node sonde-bassin.js --valeur 87  une seule valeur au choix en °C
//   options : --device t7  --interval 5  (MQTT_URL pour changer de broker)
//   variables MQTT_USERNAME et MQTT_PASSWORD pour changer de compte
const mqtt = require('mqtt');

const args = process.argv.slice(2);
const option = (name, fallback) => {
  const i = args.indexOf(name);
  return i >= 0 && args[i + 1] ? args[i + 1] : fallback;
};

const brokerUrl = process.env.MQTT_URL ?? 'mqtt://localhost:1883';
const deviceId = option('--device', 't7');
const intervalSeconds = Number(option('--interval', '5'));
const topic = `capteurs/sonde-bassin/${deviceId}`;

const rawMessage = (celsius) =>
  JSON.stringify({
    dev: deviceId,
    v: Math.round(celsius * 100),
    u: 'cC',
    ts: Math.floor(Date.now() / 1000),
  });

// Température normale d'un bassin de loutres, entre 19 et 22 °C
const normalTemperature = () => 19 + Math.random() * 3;

// chaque capteur a son propre compte sur le broker avec son identifiant comme nom
const client = mqtt.connect(brokerUrl, {
  clientId: `simulateur-${deviceId}`,
  username: process.env.MQTT_USERNAME ?? deviceId,
  password: process.env.MQTT_PASSWORD ?? `${deviceId}-demo`,
});

async function sendOnce(celsius) {
  await client.publishAsync(topic, rawMessage(celsius), { qos: 1 });
  console.log(`${topic} : ${celsius.toFixed(1)} °C envoyé`);
}

client.on('connect', async () => {
  if (args.includes('--pic')) {
    await sendOnce(24.8);
    return client.end();
  }
  // la sonde mesure de -20 à 100 °C donc 150 °C finit en mesure suspecte
  if (args.includes('--absurde')) {
    await sendOnce(150);
    return client.end();
  }
  if (args.includes('--valeur')) {
    await sendOnce(Number(option('--valeur', '20')));
    return client.end();
  }

  console.log(`Sonde ${deviceId} connectée à ${brokerUrl}, une mesure toutes les ${intervalSeconds} s`);
  await sendOnce(normalTemperature());
  setInterval(() => sendOnce(normalTemperature()), intervalSeconds * 1000);
});

client.on('error', (error) => {
  console.error(`Erreur MQTT : ${error.message}`);
  process.exitCode = 1;
});

// joue la démo du refuge avec tous les capteurs du bassin des loutres en même temps
// chaque capteur garde son format de fabricant et son propre compte sur le broker
//
// les valeurs suivent l'heure de la journée avec un peu de bruit pour ressembler à de vraies mesures
// l'eau et l'air sont plus frais la nuit et la porte s'ouvre quelques minutes à chaque tournée de soin
// rien ne sort des plages normales donc les alertes viennent seulement des simulateurs lancés à la main
//
// utilisation
//   node scenario.js                attend que le backend réponde puis fait tourner tous les capteurs
//   node scenario.js --sans bl2,t7  laisse ces capteurs à un simulateur lancé à la main
//   variables MQTT_URL et BACKEND_URL pour changer d'adresse et SCENARIO_SANS comme --sans
const mqtt = require('mqtt');

const brokerUrl = process.env.MQTT_URL ?? 'mqtt://localhost:1883';
const backendUrl = process.env.BACKEND_URL ?? 'http://localhost/api';

const args = process.argv.slice(2);
const skipped = new Set(
  (args.includes('--sans') ? args[args.indexOf('--sans') + 1] ?? '' : process.env.SCENARIO_SANS ?? '')
    .split(',')
    .map((device) => device.trim())
    .filter(Boolean),
);

const POOL = { lat: 43.61562, lon: 7.07193 };

// la journée va de 0 à 1 avec son point le plus chaud vers 15 h
function dayCycle(now = new Date()) {
  const hours = now.getHours() + now.getMinutes() / 60;
  return Math.cos(((hours - 15) / 24) * 2 * Math.PI);
}

const noise = (spread) => (Math.random() - 0.5) * spread;
const round = (value, digits = 1) => Math.round(value * 10 ** digits) / 10 ** digits;
const seconds = () => Math.floor(Date.now() / 1000);
const iso = () => new Date().toISOString();

let weight = 9.5;
let position = { ...POOL };

// un capteur par entrée avec son type de topic son rythme et son message
const sensors = [
  {
    type: 'sonde-bassin', device: 't7', every: 15, qos: 0,
    message: () => ({ dev: 't7', v: Math.round((20.5 + dayCycle() * 1 + noise(0.3)) * 100), u: 'cC', ts: seconds() }),
  },
  {
    type: 'balance', device: 'b12', every: 30, qos: 1,
    message: () => {
      // le poids bouge de quelques grammes et revient doucement vers son niveau habituel
      weight += noise(0.04) + (9.5 - weight) * 0.1;
      return { dev: 'b12', w: Math.round(weight * 1000), u: 'g', ts: seconds() };
    },
  },
  {
    type: 'station-climat', device: 'h5', every: 30, qos: 0,
    message: () => ({ sn: 'h5', temp: round(15 + dayCycle() * 4 + noise(0.4)), hum: Math.round(68 - dayCycle() * 8 + noise(3)), time: iso() }),
  },
  {
    type: 'puce-thermique', device: 'c21', every: 60, qos: 1,
    message: () => ({ chip: 'c21', dC: Math.round((38.5 + dayCycle() * 0.2 + noise(0.3)) * 10), ts: seconds() }),
  },
  {
    type: 'balise', device: 'bl1', every: 30, qos: 0,
    message: () => ({ beacon: 'bl1', inRange: true, rssi: -62 - Math.round(Math.random() * 20), at: iso() }),
  },
  {
    type: 'balise', device: 'bl2', every: 30, qos: 0,
    message: () => ({ beacon: 'bl2', inRange: true, rssi: -62 - Math.round(Math.random() * 20), at: iso() }),
  },
  {
    type: 'collier-gps', device: 'g8', every: 30, qos: 0,
    message: () => {
      // Oscar se promène à quelques mètres du bassin sans jamais s'en éloigner
      position = {
        lat: position.lat + noise(0.0001) + (POOL.lat - position.lat) * 0.3,
        lon: position.lon + noise(0.0001) + (POOL.lon - position.lon) * 0.3,
      };
      return { dev: 'g8', lat: round(position.lat, 6), lon: round(position.lon, 6), sat: 5 + Math.round(Math.random() * 5), utc: iso() };
    },
  },
];

// la porte reste fermée sauf 3 minutes à chaque tournée toutes les 30 minutes
const DOOR = { type: 'porte', device: 'p3', every: 30 * 60, open: 3 * 60 };

function connect(device) {
  return mqtt.connect(brokerUrl, {
    clientId: `simulateur-${device}`,
    username: device,
    password: `${device}-demo`,
    reconnectPeriod: 2000,
  });
}

function publish(client, type, device, message, qos) {
  client.publish(`capteurs/${type}/${device}`, JSON.stringify(message), { qos }, (error) => {
    if (error) console.error(`${device} : envoi impossible (${error.message})`);
  });
}

// le backend publie les associations des capteurs à son démarrage
// avant ça la télémétrie rejetterait les mesures comme venant de capteurs inconnus
async function waitForBackend() {
  for (;;) {
    try {
      const response = await fetch(`${backendUrl}/sante`);
      if (response.ok) return;
    } catch {
      // pas encore démarré
    }
    console.log('En attente du backend...');
    await new Promise((resolve) => setTimeout(resolve, 5000));
  }
}

async function main() {
  await waitForBackend();
  // on laisse aux associations retenues le temps d'arriver à la télémétrie
  await new Promise((resolve) => setTimeout(resolve, 5000));
  const playing = sensors.filter((sensor) => !skipped.has(sensor.device));
  const withDoor = !skipped.has(DOOR.device);
  console.log(`Démo lancée sur ${brokerUrl} avec ${playing.length + (withDoor ? 1 : 0)} capteurs`);
  if (skipped.size) console.log(`Laissés de côté : ${[...skipped].join(', ')}`);

  for (const sensor of playing) {
    const client = connect(sensor.device);
    const send = () => publish(client, sensor.type, sensor.device, sensor.message(), sensor.qos);
    client.once('connect', () => {
      send();
      setInterval(send, sensor.every * 1000);
    });
    client.on('error', (error) => console.error(`${sensor.device} : ${error.message}`));
  }

  if (!withDoor) return;
  const door = connect(DOOR.device);
  const doorState = (etat) => {
    publish(door, DOOR.type, DOOR.device, { id: DOOR.device, etat, horodatage: iso() }, 1);
    console.log(`Porte du bassin ${etat === 'ouverte' ? 'ouverte pour la tournée' : 'refermée'}`);
  };
  door.once('connect', () => {
    doorState('fermee');
    setInterval(() => {
      doorState('ouverte');
      setTimeout(() => doorState('fermee'), DOOR.open * 1000);
    }, DOOR.every * 1000);
  });
  door.on('error', (error) => console.error(`${DOOR.device} : ${error.message}`));
}

main();

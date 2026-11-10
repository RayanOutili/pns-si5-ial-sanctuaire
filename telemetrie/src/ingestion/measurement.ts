import type { Subject } from '../registry/sensor-association';

// Grandeurs que le ms sait traiter pour l'instant
// door_state vaut 1 pour une porte ouverte et 0 pour une porte fermée
// presence vaut 1 quand l'animal est capté dans son enclos et 0 sinon
export type Quantity =
  | 'water_temperature'
  | 'weight'
  | 'door_state'
  | 'air_temperature'
  | 'air_humidity'
  | 'body_temperature'
  | 'presence'
  | 'latitude'
  | 'longitude';

// Mesure dans notre format commun, quel que soit le fabricant du capteur
export interface Measurement {
  deviceId: string;
  quantity: Quantity;
  value: number;
  unit: string;
  recordedAt: Date;
}

// Mesure rattachée à l'animal ou à l'enclos qu'elle concerne
export interface AttributedMeasurement extends Measurement {
  subject: Subject;
}

import type { Subject } from '../registry/sensor-association';

// Grandeurs que le ms sait traiter pour l'instant
export type Quantity = 'water_temperature';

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

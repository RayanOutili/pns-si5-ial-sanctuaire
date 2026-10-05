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

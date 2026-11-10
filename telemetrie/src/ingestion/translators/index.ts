import { Measurement, Quantity } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';
import { translatePoolProbe } from './pool-probe.translator';
import { translateScale } from './scale.translator';
import { translateDoor } from './door.translator';
import { translateClimateStation } from './climate-station.translator';
import { translateThermalChip } from './thermal-chip.translator';
import { translateBeacon } from './beacon.translator';
import { translateGpsCollar } from './gps-collar.translator';

// ce que le capteur sait mesurer d'après la fiche du fabricant
export interface MeasuringRange {
  min: number;
  max: number;
}

// un message peut porter plusieurs grandeurs comme la station climat
// device est l'identifiant du boîtier qui doit correspondre au topic
export interface Translation {
  device: string;
  measurements: Measurement[];
}

interface SensorModel {
  translate: (payload: unknown) => Measurement | Translation;
  ranges: Partial<Record<Quantity, MeasuringRange>>;
}

// Un traducteur par type de capteur, repéré par le 2e niveau du topic :
// capteurs/<type>/<deviceId>
const models: Record<string, SensorModel> = {
  'sonde-bassin': { translate: translatePoolProbe, ranges: { water_temperature: { min: -20, max: 100 } } },
  balance: { translate: translateScale, ranges: { weight: { min: 0, max: 300 } } },
  porte: { translate: translateDoor, ranges: { door_state: { min: 0, max: 1 } } },
  'station-climat': {
    translate: translateClimateStation,
    ranges: { air_temperature: { min: -40, max: 80 }, air_humidity: { min: 0, max: 100 } },
  },
  'puce-thermique': { translate: translateThermalChip, ranges: { body_temperature: { min: 25, max: 45 } } },
  balise: { translate: translateBeacon, ranges: { presence: { min: 0, max: 1 } } },
  'collier-gps': {
    translate: translateGpsCollar,
    ranges: { latitude: { min: -90, max: 90 }, longitude: { min: -180, max: 180 } },
  },
};

function model(sensorType: string): SensorModel {
  const found = models[sensorType];
  if (!found) {
    throw new RejectedMessageError(`type de capteur inconnu : ${sensorType}`);
  }
  return found;
}

export function translate(sensorType: string, payload: unknown): Translation {
  const result = model(sensorType).translate(payload);
  if ('measurements' in result) return result;
  return { device: result.deviceId, measurements: [result] };
}

export function measuringRange(sensorType: string, quantity: Quantity): MeasuringRange {
  const range = model(sensorType).ranges[quantity];
  if (!range) {
    throw new RejectedMessageError(`le capteur ${sensorType} ne mesure pas ${quantity}`);
  }
  return range;
}

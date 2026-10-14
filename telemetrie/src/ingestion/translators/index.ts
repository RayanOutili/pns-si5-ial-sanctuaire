import { Measurement } from '../measurement';
import { RejectedMessageError } from '../rejected-message.error';
import { translatePoolProbe } from './pool-probe.translator';
import { translateScale } from './scale.translator';
import { translateDoor } from './door.translator';

// ce que le capteur sait mesurer d'après la fiche du fabricant
export interface MeasuringRange {
  min: number;
  max: number;
}

interface SensorModel {
  translate: (payload: unknown) => Measurement;
  range: MeasuringRange;
}

// Un traducteur par type de capteur, repéré par le 2e niveau du topic :
// capteurs/<type>/<deviceId>
const models: Record<string, SensorModel> = {
  'sonde-bassin': { translate: translatePoolProbe, range: { min: -20, max: 100 } },
  balance: { translate: translateScale, range: { min: 0, max: 300 } },
  porte: { translate: translateDoor, range: { min: 0, max: 1 } },
};

function model(sensorType: string): SensorModel {
  const found = models[sensorType];
  if (!found) {
    throw new RejectedMessageError(`type de capteur inconnu : ${sensorType}`);
  }
  return found;
}

export function translate(sensorType: string, payload: unknown): Measurement {
  return model(sensorType).translate(payload);
}

export function measuringRange(sensorType: string): MeasuringRange {
  return model(sensorType).range;
}
